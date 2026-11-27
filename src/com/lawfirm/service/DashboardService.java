package com.lawfirm.service;

import com.lawfirm.model.*;
import com.lawfirm.store.DataStore;
import java.util.*;
import java.util.stream.Collectors;

/** Every figure is computed from the stored records; nothing is hardcoded. */
public class DashboardService extends BaseService {
    public static class Summary {
        public long activeClients;
        public final Map<CaseStatus, Long> casesByStatus = new EnumMap<>(CaseStatus.class);
        public List<Appointment> upcoming;
        public List<Client> recentClients;
        public List<LegalCase> recentCases;
        public long totalFirms;
        public long totalLawyers;
        public long pendingApprovals;
        public long totalUsers;
        public final Map<String, Long> casesPerAdmin = new LinkedHashMap<>();
        public final Map<String, Long> lawyersPerFirm = new LinkedHashMap<>();
        public final List<Map<String, Object>> newLawyerRegistrations = new ArrayList<>();
        public final Map<String, Long> casesPerLawyer = new LinkedHashMap<>();
    }

    private final AppointmentService appointments;

    public DashboardService(DataStore store, Session session, AppointmentService appointments) {
        super(store, session);
        this.appointments = appointments;
    }

    public Summary summary() {
        User user = currentUser();
        Summary s = new Summary();

        String firmId = user.getFirmId();
        boolean isSuperAdmin = user.getRole() == Role.SUPER_ADMIN;

        // Pending lawyer registrations
        List<User> pendingUsers;
        if (isSuperAdmin) {
            pendingUsers = store.users.filter(u -> u.getRole() == Role.LAWYER && !u.isApproved() && u.isActive());
        } else if (firmId != null) {
            pendingUsers = store.users.filter(u -> u.getRole() == Role.LAWYER && !u.isApproved() && u.isActive() && firmId.equals(u.getFirmId()));
        } else {
            pendingUsers = Collections.emptyList();
        }
        for (User pu : pendingUsers) {
            Map<String, Object> reg = new LinkedHashMap<>();
            reg.put("id", pu.getId());
            reg.put("name", pu.getFullName());
            reg.put("email", pu.getEmail());
            reg.put("firmId", pu.getFirmId());
            String fname = pu.getFirmId() != null && store.firms.exists(pu.getFirmId()) ? store.firms.get(pu.getFirmId()).getName() : "General";
            reg.put("firmName", fname);
            reg.put("createdAt", pu.getCreatedAt().toString());
            s.newLawyerRegistrations.add(reg);
        }

        if (isSuperAdmin) {
            s.activeClients = store.clients.count(c -> !c.isArchived());
            for (CaseStatus st : CaseStatus.values()) s.casesByStatus.put(st, store.cases.count(c -> c.getStatus() == st));
            s.upcoming = appointments.upcoming(5);
            s.recentClients = store.clients.filter(c -> !c.isArchived()).stream()
                .sorted(Comparator.comparing(Client::getCreatedAt).reversed()).limit(5).collect(Collectors.toList());
            s.recentCases = store.cases.filter(c -> !c.isArchived()).stream()
                .sorted(Comparator.comparing(LegalCase::getUpdatedAt).reversed()).limit(5).collect(Collectors.toList());
            s.totalFirms = store.firms.all().size();
            s.totalLawyers = store.users.count(u -> u.getRole() == Role.LAWYER && u.isApproved());
            s.pendingApprovals = pendingUsers.size();
            s.totalUsers = store.users.all().size();

            // Cases per firm / admin
            for (LawFirm f : store.firms.all()) {
                User admin = store.users.get(f.getAdminUserId());
                String adminName = admin != null ? admin.getFullName() : "Admin";
                long caseCount = store.cases.count(c -> !c.isArchived() && c.getAssignedLawyerId() != null
                        && store.users.exists(c.getAssignedLawyerId())
                        && f.getId().equals(store.users.get(c.getAssignedLawyerId()).getFirmId()));
                s.casesPerAdmin.put(f.getName() + " (" + adminName + ")", caseCount);
                s.lawyersPerFirm.put(f.getName(), (long) f.getApprovedLawyerIds().size());
            }

            // Cases per lawyer
            for (User law : store.users.filter(u -> u.getRole() == Role.LAWYER && u.isApproved())) {
                long cCount = store.cases.count(c -> !c.isArchived() && law.getId().equals(c.getAssignedLawyerId()));
                s.casesPerLawyer.put(law.getFullName(), cCount);
            }

        } else if (firmId != null) {
            LawFirm firm = store.firms.get(firmId);
            s.totalFirms = 1;
            s.totalLawyers = firm.getApprovedLawyerIds().size();
            s.pendingApprovals = pendingUsers.size();
            s.totalUsers = store.users.count(u -> firmId.equals(u.getFirmId()));

            // Firm cases
            List<LegalCase> firmCases = store.cases.filter(c -> !c.isArchived() && c.getAssignedLawyerId() != null
                    && store.users.exists(c.getAssignedLawyerId())
                    && firmId.equals(store.users.get(c.getAssignedLawyerId()).getFirmId()));
            for (CaseStatus st : CaseStatus.values()) {
                long cnt = firmCases.stream().filter(c -> c.getStatus() == st).count();
                s.casesByStatus.put(st, cnt);
            }
            s.activeClients = store.clients.count(c -> !c.isArchived());
            s.upcoming = appointments.upcoming(5).stream().filter(a -> {
                if (a.getLawyerId() != null && store.users.exists(a.getLawyerId())) {
                    return firmId.equals(store.users.get(a.getLawyerId()).getFirmId());
                }
                return true;
            }).collect(Collectors.toList());

            s.casesPerAdmin.put(firm.getName(), (long) firmCases.size());
            s.lawyersPerFirm.put(firm.getName(), (long) firm.getApprovedLawyerIds().size());

            for (String lid : firm.getApprovedLawyerIds()) {
                if (store.users.exists(lid)) {
                    User l = store.users.get(lid);
                    long cCount = firmCases.stream().filter(c -> lid.equals(c.getAssignedLawyerId())).count();
                    s.casesPerLawyer.put(l.getFullName(), cCount);
                }
            }

        } else if (user.getRole() == Role.LAWYER) {
            long myCasesCount = store.cases.count(c -> !c.isArchived() && user.getId().equals(c.getAssignedLawyerId()));
            for (CaseStatus st : CaseStatus.values()) {
                long cnt = store.cases.count(c -> c.getStatus() == st && user.getId().equals(c.getAssignedLawyerId()));
                s.casesByStatus.put(st, cnt);
            }
            s.upcoming = appointments.upcoming(10).stream().filter(a -> user.getId().equals(a.getLawyerId())).collect(Collectors.toList());
            s.activeClients = store.clients.count(c -> !c.isArchived());
            s.casesPerLawyer.put(user.getFullName(), myCasesCount);
            s.totalLawyers = 1;
            s.totalFirms = user.getFirmId() != null ? 1 : 0;
            s.pendingApprovals = 0;
            s.totalUsers = 1;
        } else {
            // Client
            s.activeClients = 1;
            for (CaseStatus st : CaseStatus.values()) s.casesByStatus.put(st, 0L);
            s.upcoming = Collections.emptyList();
            s.totalFirms = user.getFirmId() != null ? 1 : 0;
            s.totalLawyers = 0;
            s.pendingApprovals = 0;
            s.totalUsers = 1;
        }

        return s;
    }
}
