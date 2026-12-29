package net.pixelpen.journal.model;

import android.content.Context;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Properties;

/**
 * Tiny on-disk map: absolutePath -> createdMillis (epoch).
 *
 * <p>One map for the whole process, however many of these are made. Each screen used to load
 * its own copy and save it back whole, so the Tree, holding a copy loaded before the Calendar
 * wrote a back-dated entry, saved over that entry -- and the note was then listed under today.
 */
public class CreationIndex {
    private static final String FILENAME = "creation_index.properties";
    private static final Properties props = new Properties();
    private static File storeFile;

    public CreationIndex(Context ctx) {
        synchronized (CreationIndex.class) {
            if (storeFile == null) {
                storeFile = new File(ctx.getApplicationContext().getFilesDir(), FILENAME);
                if (storeFile.exists()) {
                    try (FileInputStream in = new FileInputStream(storeFile)) {
                        props.load(in);
                    } catch (Exception ignored) { }
                }
            }
        }
    }

    /**
     * When a note was written about: the stamp on its first line, which travels with the file
     * through copies, syncs and restores; refined by the index when the two agree to the minute
     * (the stamp has no seconds); the index alone when there is no stamp; and the modified time
     * as the last resort.
     */
    public static long resolve(final File f, final CreationIndex index) {
        final Long stamp = firstLineStamp(f);
        final Long stored = index != null ? index.get(f) : null;
        if (stamp != null) {
            return (stored != null && Math.abs(stored - stamp) < 60_000L) ? stored : stamp;
        }
        if (stored != null && stored > 0L) {
            return stored;
        }
        return f.lastModified();
    }

    private static Long firstLineStamp(final File f) {
        try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(
                new FileInputStream(f), "UTF-8"))) {
            final String first = r.readLine();
            return first == null ? null : net.pixelpen.journal.util.NoteTimestamp.parseStamp(first);
        } catch (Exception e) {
            return null;
        }
    }

    public void put(File f, long createdMillis) {
        synchronized (CreationIndex.class) {
            if (f == null) return;
            props.setProperty(f.getAbsolutePath(), Long.toString(createdMillis));
        }
    }

    public Long get(File f) {
        synchronized (CreationIndex.class) {
            if (f == null) return null;
            String v = props.getProperty(f.getAbsolutePath());
            if (v == null) return null;
            try {
                return Long.parseLong(v);
            } catch (NumberFormatException e) {
                return null;
            }
        }
    }

    /**
     * Forget a note, after it is deleted.
     *
     * <p>Without this a deleted entry stays in the map under its path, and a new note later given
     * the same title in the same folder would inherit the dead one's creation time and sort to
     * where the old entry used to be.
     */
    public void remove(final File f) {
        synchronized (CreationIndex.class) {
            if (f != null) {
                props.remove(f.getAbsolutePath());
            }
        }
    }

    /**
     * Carry a note's creation time to its new path, after a rename or a move.
     *
     * <p>This map is keyed by absolute path, so moving a file otherwise orphans its entry: the
     * note arrives at the new path with nothing recorded and falls back to its modified time,
     * which the move itself may just have changed. Renaming an entry out of its folder would then
     * quietly reorder it.
     */
    public void moved(final File from, final File to) {
        synchronized (CreationIndex.class) {
            if (from == null || to == null) {
                return;
            }
            final String v = props.getProperty(from.getAbsolutePath());
            if (v != null) {
                props.remove(from.getAbsolutePath());
                props.setProperty(to.getAbsolutePath(), v);
            }
        }
    }

    /** Persist to disk; call after batching writes. */
    public void save() {
        synchronized (CreationIndex.class) {
            try (FileOutputStream out = new FileOutputStream(storeFile)) {
                props.store(out, "Autumn creation index: absolute path -> creation time (epoch millis)");
            } catch (Exception ignored) { }
        }
    }
}
