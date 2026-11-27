package com.lawfirm.ui;

import com.lawfirm.model.*;
import java.nio.file.*;
import java.util.List;

public class DocumentScreen extends Screen {
    public DocumentScreen(AppContext ctx) { super(ctx); }
    @Override public String title() { return "Documents"; }

    @Override public void run() {
        String c;
        while (!(c = menu("Find documents", "Upload a document")).equals("0")) {
            switch (c) {
                case "1": io.guard(this::find); break;
                case "2": io.guard(() -> upload(io.ask("Client ID"), null)); break;
                default: io.warn("Choose one of the listed numbers.");
            }
        }
    }

    private void find() {
        String q = io.ask("Search title or file name (Enter for all)");
        DocumentCategory cat = io.choose("Category", DocumentCategory.values(), true);
        String cl = io.ask("Client ID (Enter for all)");
        List<DocumentRecord> rows = ctx.documents.search(q, cat, cl.isEmpty() ? null : cl.toUpperCase(), null);
        DocumentRecord d = io.pick("Documents", rows,
            x -> String.format("%-8s %-28s %-15s %-18s %s", x.getId(), Fmt.clip(x.getTitle(), 28), x.getCategory(), Fmt.clip(ctx.clientName(x.getClientId()), 18), Fmt.size(x.getSizeBytes())), DocumentRecord::getId);
        if (d != null) detail(d);
    }

    void upload(String clientId, String caseId) throws java.io.IOException {
        Client client = ctx.clients.get(clientId);
        if (caseId == null) {
            String v = io.askOptional("Case ID");
            caseId = v.isEmpty() ? null : ctx.cases.get(v).getId();
        }
        Path file = Paths.get(io.ask("Path of the file to upload"));
        String title = io.ask("Document title");
        DocumentCategory cat = io.choose("Category", DocumentCategory.values(), false);
        DocumentRecord d = ctx.documents.upload(file, client.getId(), caseId, title, cat, io.askOptional("Description"));
        io.ok("Document " + d.getId() + " stored in the private vault.");
    }

    private void detail(DocumentRecord d) {
        while (true) {
            io.title(d.getTitle() + "  (" + d.getId() + ")");
            io.say("  Category: " + d.getCategory() + "   File: " + d.getOriginalFileName() + " (" + Fmt.size(d.getSizeBytes()) + ")");
            io.say("  Client: " + ctx.clientName(d.getClientId()) + "   Case: " + ctx.caseTitle(d.getCaseId()));
            io.say("  Uploaded: " + Fmt.when(d.getCreatedAt()) + " by " + ctx.userName(d.getUploadedBy()));
            io.say("  Description: " + Fmt.val(d.getDescription()));
            String c = io.ask("\n  D download a copy, X delete, Enter = back").toLowerCase();
            if (c.isEmpty()) return;
            if (c.equals("d")) io.guard(() -> io.ok("Copy saved to " + ctx.documents.export(d.getId(), Paths.get(io.ask("Folder to save into")))));
            else if (c.equals("x")) {
                boolean[] gone = { false };
                io.guard(() -> { if (io.confirm("Permanently delete this document")) { ctx.documents.delete(d.getId()); io.ok("Document deleted."); gone[0] = true; } });
                if (gone[0]) return;
            } else io.warn("Choose one of the listed letters.");
        }
    }
}
