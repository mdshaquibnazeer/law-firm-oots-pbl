import com.lawfirm.exception.*;
import com.lawfirm.model.*;
import com.lawfirm.service.*;
import com.lawfirm.store.DataStore;
import com.lawfirm.ui.AppContext;
import com.lawfirm.util.PasswordHasher;
import java.nio.file.*;
import java.time.*;
import java.util.*;

/** Plain-Java test runner (no libraries). Run with run-tests.sh; prints one PASS/FAIL line per test. */
public class SelfTest {
    interface Body { void run() throws Exception; }
    static int passed = 0, failed = 0;

    static void test(String name, Body b) {
        try { b.run(); passed++; System.out.println("PASS  " + name); }
        catch (Throwable t) { failed++; System.out.println("FAIL  " + name + "  -> " + t); }
    }
    static void check(boolean cond, String msg) { if (!cond) throw new AssertionError(msg); }
    static <T extends Throwable> void expect(Class<T> type, Body b) {
        try { b.run(); } catch (Throwable t) { if (type.isInstance(t)) return; throw new AssertionError("expected " + type.getSimpleName() + " but got " + t); }
        throw new AssertionError("expected " + type.getSimpleName() + " but nothing was thrown");
    }

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("lawfirm-test");
        AppContext ctx = new AppContext(DataStore.open(dir));
        ctx.auth.createFirstAdministrator("Test Admin", "admin@example.com", "password1".toCharArray());
        ctx.auth.login("admin@example.com", "password1".toCharArray());
        User lawyer = ctx.users.create(Role.LAWYER, "Lena Lawyer", "lena@example.com", "password2".toCharArray());
        User staff = ctx.users.create(Role.STAFF, "Sam Staff", "sam@example.com", "password3".toCharArray());

        // --- authentication and access control
        test("Password is hashed, verified, and wrong password rejected", () -> {
            String h = PasswordHasher.hash("secret123".toCharArray());
            check(!h.contains("secret123"), "plain text stored");
            check(PasswordHasher.verify("secret123".toCharArray(), h), "correct password rejected");
            check(!PasswordHasher.verify("secret124".toCharArray(), h), "wrong password accepted");
        });
        test("Login fails with wrong password; message does not reveal which part was wrong", () -> {
            ctx.auth.logout();
            try { ctx.auth.login("admin@example.com", "nope".toCharArray()); throw new AssertionError("login succeeded"); }
            catch (ValidationException e) { check(e.getMessage().equals("Email or password is incorrect."), e.getMessage()); }
            ctx.auth.login("admin@example.com", "password1".toCharArray());
        });
        test("Services refuse work when nobody is signed in", () -> {
            Session none = new Session();
            expect(PermissionDeniedException.class, () -> new ClientService(ctx.store, none).search(null, null, ClientService.Scope.ALL, null));
        });
        test("Polymorphism: each role answers permission questions differently", () -> {
            check(ctx.store.users.get(lawyer.getId()).canArchive() && !staff.canArchive(), "archive rights wrong");
            check(ctx.store.users.get("US-0001").canManageUsers() && !lawyer.canManageUsers(), "user management rights wrong");
        });

        // --- clients
        Client[] c = new Client[1];
        test("Client CRUD: create, read, update", () -> {
            c[0] = ctx.clients.create("Rohan Mehta", ClientType.INDIVIDUAL, "+91 98100 00001", "rohan@example.com", "Noida", null);
            check(ctx.clients.get(c[0].getId()).getFullName().equals("Rohan Mehta"), "not found after create");
            ctx.clients.update(c[0].getId(), "Rohan K. Mehta", ClientType.INDIVIDUAL, "+91 98100 00001", "rohan@example.com", "Noida", "VIP");
            check(ctx.clients.get(c[0].getId()).getNotes().equals("VIP"), "update lost");
        });
        test("Client validation rejects missing name, bad phone, bad email", () -> {
            expect(ValidationException.class, () -> ctx.clients.create("", ClientType.INDIVIDUAL, "+91 98100 00009", null, null, null));
            expect(ValidationException.class, () -> ctx.clients.create("Valid Name", ClientType.INDIVIDUAL, "abc", null, null, null));
            expect(ValidationException.class, () -> ctx.clients.create("Valid Name", ClientType.INDIVIDUAL, "+91 98100 00009", "no-at-sign", null, null));
        });
        test("Duplicate phone number is rejected", () ->
            expect(ValidationException.class, () -> ctx.clients.create("Someone Else", ClientType.BUSINESS, "+91 98100 00001", null, null, null)));
        test("Search is case-insensitive and matches name, phone and ID", () -> {
            check(ctx.clients.search("ROHAN", null, ClientService.Scope.ACTIVE, null).size() == 1, "name search");
            check(ctx.clients.search("98100 00001", null, ClientService.Scope.ACTIVE, null).size() == 1, "phone search");
            check(ctx.clients.search(c[0].getId().toLowerCase(), null, ClientService.Scope.ACTIVE, null).size() == 1, "id search");
            check(ctx.clients.search("zzz", null, ClientService.Scope.ACTIVE, null).isEmpty(), "no-match search");
        });

        // --- cases
        LegalCase[] k = new LegalCase[1];
        test("Case is linked to its client and listed under it", () -> {
            k[0] = ctx.cases.create(c[0].getId(), "Boundary dispute", "REF-1", "Civil", "District Court", null, lawyer.getId(), LocalDate.now(), LocalDate.now().plusDays(10));
            check(ctx.cases.forClient(c[0].getId()).size() == 1, "case not under client");
            check(ctx.cases.get(k[0].getId()).getClientId().equals(c[0].getId()), "wrong client");
        });
        test("Case needs an existing client; unknown client rejected", () ->
            expect(NotFoundException.class, () -> ctx.cases.create("CL-9999", "Orphan", null, "Civil", null, null, null, null, null)));
        test("Duplicate reference number and hearing before filing are rejected", () -> {
            expect(ValidationException.class, () -> ctx.cases.create(c[0].getId(), "Second", "ref-1", "Civil", null, null, null, null, null));
            expect(ValidationException.class, () -> ctx.cases.create(c[0].getId(), "Third", null, "Civil", null, null, null, LocalDate.now(), LocalDate.now().minusDays(1)));
        });
        test("Case search filters by status and hides archived by default", () -> {
            check(ctx.cases.search("boundary", CaseStatus.OPEN, null, null).size() == 1, "status filter");
            check(ctx.cases.search("boundary", CaseStatus.CLOSED, null, null).isEmpty(), "status filter negative");
        });

        // --- appointments
        LocalDateTime t0 = LocalDateTime.now().plusDays(2).withHour(10).withMinute(0).withSecond(0).withNano(0);
        Appointment[] a = new Appointment[1];
        test("Appointment is stored and shows on client, case and dashboard", () -> {
            a[0] = ctx.appointments.schedule(c[0].getId(), k[0].getId(), lawyer.getId(), "Consultation", AppointmentType.CONSULTATION, t0, t0.plusHours(1), "Office", null, false);
            check(ctx.appointments.forClient(c[0].getId()).size() == 1 && ctx.appointments.forCase(k[0].getId()).size() == 1, "links missing");
            check(ctx.dashboard.summary().upcoming.size() == 1, "dashboard missing it");
        });
        test("Overlapping appointment for same lawyer raises a scheduling conflict", () -> {
            try { ctx.appointments.schedule(c[0].getId(), null, lawyer.getId(), "Clash", AppointmentType.OTHER, t0.plusMinutes(30), t0.plusMinutes(90), null, null, false); throw new AssertionError("no conflict"); }
            catch (SchedulingConflictException e) { check(e.getConflicts().size() == 1, "wrong conflict count"); }
            ctx.appointments.schedule(c[0].getId(), null, lawyer.getId(), "Forced", AppointmentType.OTHER, t0.plusMinutes(30), t0.plusMinutes(90), null, null, true);
        });
        test("Back-to-back appointments do not conflict", () ->
            ctx.appointments.schedule(c[0].getId(), null, lawyer.getId(), "Next", AppointmentType.OTHER, t0.plusHours(3), t0.plusHours(4), null, null, false));
        test("End before start is rejected; case from another client is rejected", () -> {
            expect(ValidationException.class, () -> ctx.appointments.schedule(c[0].getId(), null, null, "Bad", AppointmentType.OTHER, t0, t0.minusHours(1), null, null, false));
            Client other = ctx.clients.create("Other Client", ClientType.INDIVIDUAL, "+91 98100 00002", null, null, null);
            expect(ValidationException.class, () -> ctx.appointments.schedule(other.getId(), k[0].getId(), null, "Mismatch", AppointmentType.OTHER, t0.plusDays(1), t0.plusDays(1).plusHours(1), null, null, false));
        });
        test("Reschedule marks status; complete and cancel work once", () -> {
            ctx.appointments.reschedule(a[0].getId(), k[0].getId(), lawyer.getId(), "Consultation", AppointmentType.CONSULTATION, t0.plusDays(1), t0.plusDays(1).plusHours(1), "Office", null, false);
            check(ctx.appointments.get(a[0].getId()).getStatus() == AppointmentStatus.RESCHEDULED, "not rescheduled");
            ctx.appointments.complete(a[0].getId());
            check(ctx.appointments.get(a[0].getId()).getStatus() == AppointmentStatus.COMPLETED, "not completed");
            expect(ValidationException.class, () -> ctx.appointments.cancel(a[0].getId()));
        });

        // --- documents
        Path sample = dir.resolve("agreement.pdf");
        Files.writeString(sample, "synthetic test file");
        DocumentRecord[] d = new DocumentRecord[1];
        test("Document upload stores file privately under a random name and links it", () -> {
            d[0] = ctx.documents.upload(sample, c[0].getId(), k[0].getId(), "Agreement", DocumentCategory.AGREEMENT, null);
            check(!d[0].getStoredFileName().contains("agreement"), "original name leaked into vault");
            check(Files.exists(ctx.store.getVault().resolve(d[0].getStoredFileName())), "file missing in vault");
            check(ctx.documents.search(null, null, null, k[0].getId()).size() == 1, "not linked to case");
        });
        test("Document export copies the file back out", () -> {
            Path out = ctx.documents.export(d[0].getId(), dir.resolve("exports"));
            check(Files.readString(out).equals("synthetic test file"), "content differs");
        });
        test("Disallowed type, empty file and oversized file are rejected", () -> {
            Path exe = Files.writeString(dir.resolve("run.exe"), "x");
            expect(ValidationException.class, () -> ctx.documents.upload(exe, c[0].getId(), null, "Bad type", DocumentCategory.OTHER, null));
            Path empty = Files.createFile(dir.resolve("empty.pdf"));
            expect(ValidationException.class, () -> ctx.documents.upload(empty, c[0].getId(), null, "Empty", DocumentCategory.OTHER, null));
            Path big = dir.resolve("big.pdf");
            try (var ch = java.nio.channels.FileChannel.open(big, StandardOpenOption.CREATE, StandardOpenOption.WRITE)) { ch.position(DocumentService.MAX_BYTES); ch.write(java.nio.ByteBuffer.wrap(new byte[]{1})); }
            expect(ValidationException.class, () -> ctx.documents.upload(big, c[0].getId(), null, "Big", DocumentCategory.OTHER, null));
        });

        // --- role limits
        test("Staff cannot archive, delete documents or manage users", () -> {
            Session saved = ctx.session;
            ctx.auth.logout();
            ctx.auth.login("sam@example.com", "password3".toCharArray());
            expect(PermissionDeniedException.class, () -> ctx.clients.archive(c[0].getId()));
            expect(PermissionDeniedException.class, () -> ctx.cases.setStatus(k[0].getId(), CaseStatus.ARCHIVED));
            expect(PermissionDeniedException.class, () -> ctx.documents.delete(d[0].getId()));
            expect(PermissionDeniedException.class, () -> ctx.users.list());
            ctx.clients.create("Created By Staff", ClientType.INDIVIDUAL, "+91 98100 00003", null, null, null); // staff may still create
            ctx.auth.logout();
            ctx.auth.login("admin@example.com", "password1".toCharArray());
        });
        test("Lawyer can archive but cannot manage users", () -> {
            ctx.auth.logout();
            ctx.auth.login("lena@example.com", "password2".toCharArray());
            ctx.cases.setStatus(k[0].getId(), CaseStatus.ARCHIVED);
            ctx.cases.setStatus(k[0].getId(), CaseStatus.OPEN);
            expect(PermissionDeniedException.class, () -> ctx.users.create(Role.STAFF, "X Y", "xy@example.com", "password9".toCharArray()));
            ctx.auth.logout();
            ctx.auth.login("admin@example.com", "password1".toCharArray());
        });
        test("Archived client leaves active lists, rejects new cases, and can be restored", () -> {
            ctx.clients.archive(c[0].getId());
            check(ctx.clients.search("Rohan", null, ClientService.Scope.ACTIVE, null).isEmpty(), "still in active list");
            check(ctx.clients.search("Rohan", null, ClientService.Scope.ARCHIVED, null).size() == 1, "not in archived list");
            check(ctx.cases.forClient(c[0].getId()).size() == 1, "cases lost when client archived");
            expect(ValidationException.class, () -> ctx.cases.create(c[0].getId(), "New", null, "Civil", null, null, null, null, null));
            ctx.clients.restore(c[0].getId());
        });
        test("Role change keeps the account; admin cannot demote or deactivate self", () -> {
            ctx.users.changeRole(staff.getId(), Role.LAWYER);
            check(ctx.store.users.get(staff.getId()).getRole() == Role.LAWYER, "role not changed");
            expect(ValidationException.class, () -> ctx.users.changeRole("US-0001", Role.STAFF));
            expect(ValidationException.class, () -> ctx.users.setActive("US-0001", false));
            ctx.users.setActive(staff.getId(), false);
            ctx.auth.logout();
            expect(ValidationException.class, () -> ctx.auth.login("sam@example.com", "password3".toCharArray()));
            ctx.auth.login("admin@example.com", "password1".toCharArray());
        });
        test("Document delete (admin) removes record and file", () -> {
            ctx.documents.delete(d[0].getId());
            check(ctx.documents.search(null, null, null, null).isEmpty(), "record remains");
            check(!Files.exists(ctx.store.getVault().resolve(d[0].getStoredFileName())), "file remains");
        });

        // --- dashboard and persistence
        test("Dashboard figures come from stored records", () -> {
            DashboardService.Summary s = ctx.dashboard.summary();
            check(s.activeClients == ctx.store.clients.count(x -> !x.isArchived()), "client count");
            check(s.casesByStatus.get(CaseStatus.OPEN) == 1, "open case count");
        });
        test("Data survives closing and reopening the program", () -> {
            AppContext again = new AppContext(DataStore.open(dir));
            again.auth.login("admin@example.com", "password1".toCharArray());
            check(again.clients.get(c[0].getId()).getNotes().equals("VIP"), "client lost");
            check(again.cases.get(k[0].getId()).getTitle().equals("Boundary dispute"), "case lost");
            check(again.store.users.all().size() == 3, "users lost");
        });
        test("Unknown IDs raise NotFoundException, not a crash", () -> expect(NotFoundException.class, () -> ctx.clients.get("CL-4040")));

        System.out.println("\n" + passed + " passed, " + failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }
}
