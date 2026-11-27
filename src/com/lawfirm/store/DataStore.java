package com.lawfirm.store;

import com.lawfirm.model.*;
import java.io.*;
import java.nio.file.*;

/** All repositories plus saving to and loading from one file on disk (file I/O, serialization). */
public class DataStore implements Serializable {
    private static final long serialVersionUID = 2L;

    public final Repository<User> users = new Repository<>("User", "US");
    public final Repository<Client> clients = new Repository<>("Client", "CL");
    public final Repository<LegalCase> cases = new Repository<>("Case", "CS");
    public final Repository<Appointment> appointments = new Repository<>("Appointment", "AP");
    public final Repository<DocumentRecord> documents = new Repository<>("Document", "DC");
    public final Repository<LawFirm> firms = new Repository<>("Firm", "FM");
    public final Repository<Notification> notifications = new Repository<>("Notification", "NT");

    private transient Path file;
    private transient Path vault;

    public static DataStore open(Path dataDir) throws IOException {
        Files.createDirectories(dataDir);
        Path file = dataDir.resolve("store.ser");
        DataStore store = new DataStore();
        if (Files.exists(file)) {
            try (ObjectInputStream in = new ObjectInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
                store = (DataStore) in.readObject();
            } catch (ClassNotFoundException e) {
                throw new IOException("The data file is from an incompatible version.", e);
            }
        }
        store.file = file;
        store.vault = Files.createDirectories(dataDir.resolve("vault"));
        return store;
    }

    /** Writes to a temporary file first so a crash cannot corrupt existing data. */
    public synchronized void save() {
        if (file == null) return;
        Path tmp = file.resolveSibling("store.tmp");
        try (ObjectOutputStream out = new ObjectOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))) {
            out.writeObject(this);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save data.", e);
        }
        for (int attempt = 0; attempt < 10; attempt++) {
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
                return;
            } catch (IOException e) {
                if (attempt == 9) throw new UncheckedIOException("Could not save data.", e);
                try {
                    Thread.sleep(60 * (attempt + 1));
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    public Path getVault() { return vault; }
}
