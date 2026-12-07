package fr.carnet;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/** Base de données locale : tout reste sur le téléphone. */
public class Db extends SQLiteOpenHelper {

    public static class Entry {
        public long id;
        public long ts;          // date et heure
        public int duration;     // minutes, 0 = non renseigné
        public String type;      // type de rapport / pénétration
        public String positions; // texte libre
        public int wet;          // -1 non renseigné, 0 non, 1 oui
        public int foreplay;     // minutes, 0 = non renseigné
        public int moodMe, moodHer;          // 0 non renseigné, sinon 1..5
        public int pleasureMe, pleasureHer;  // 0 non renseigné, sinon 1..5
        public int satisfMe, satisfHer;      // 0 non renseigné, sinon 1..5
        public int painMe, painHer;          // 0 non renseigné, sinon 1..5
        public String notes;
    }

    private static Db instance;

    public static synchronized Db get(Context c) {
        if (instance == null) instance = new Db(c.getApplicationContext());
        return instance;
    }

    private Db(Context c) {
        super(c, "carnet.db", null, 2);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE entry (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "ts INTEGER NOT NULL," +
                "duration INTEGER NOT NULL DEFAULT 0," +
                "foreplay INTEGER NOT NULL DEFAULT 0," +
                "type TEXT," +
                "positions TEXT," +
                "wet INTEGER NOT NULL DEFAULT -1," +
                "mood_me INTEGER NOT NULL DEFAULT 0," +
                "mood_her INTEGER NOT NULL DEFAULT 0," +
                "pleasure_me INTEGER NOT NULL DEFAULT 0," +
                "pleasure_her INTEGER NOT NULL DEFAULT 0," +
                "satisf_me INTEGER NOT NULL DEFAULT 0," +
                "satisf_her INTEGER NOT NULL DEFAULT 0," +
                "pain_me INTEGER NOT NULL DEFAULT 0," +
                "pain_her INTEGER NOT NULL DEFAULT 0," +
                "notes TEXT)");
        db.execSQL("CREATE INDEX idx_ts ON entry(ts)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int o, int n) {
        if (o < 2) {
            String[] cols = {"foreplay", "pleasure_me", "pleasure_her", "pain_me", "pain_her"};
            for (String col : cols) {
                try {
                    db.execSQL("ALTER TABLE entry ADD COLUMN " + col + " INTEGER NOT NULL DEFAULT 0");
                } catch (Exception ignored) { }
            }
        }
    }

    private ContentValues values(Entry e) {
        ContentValues cv = new ContentValues();
        cv.put("ts", e.ts);
        cv.put("duration", e.duration);
        cv.put("foreplay", e.foreplay);
        cv.put("type", e.type);
        cv.put("positions", e.positions);
        cv.put("wet", e.wet);
        cv.put("mood_me", e.moodMe);
        cv.put("mood_her", e.moodHer);
        cv.put("pleasure_me", e.pleasureMe);
        cv.put("pleasure_her", e.pleasureHer);
        cv.put("satisf_me", e.satisfMe);
        cv.put("satisf_her", e.satisfHer);
        cv.put("pain_me", e.painMe);
        cv.put("pain_her", e.painHer);
        cv.put("notes", e.notes);
        return cv;
    }

    public synchronized long save(Entry e) {
        SQLiteDatabase db = getWritableDatabase();
        if (e.id > 0) {
            db.update("entry", values(e), "_id=?", new String[]{String.valueOf(e.id)});
            return e.id;
        }
        return db.insert("entry", null, values(e));
    }

    public synchronized void delete(long id) {
        getWritableDatabase().delete("entry", "_id=?", new String[]{String.valueOf(id)});
    }

    public Entry get(long id) {
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM entry WHERE _id=?",
                new String[]{String.valueOf(id)});
        try {
            return c.moveToFirst() ? read(c) : null;
        } finally {
            c.close();
        }
    }

    public ArrayList<Entry> all() {
        ArrayList<Entry> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM entry ORDER BY ts DESC", null);
        try {
            while (c.moveToNext()) out.add(read(c));
        } finally {
            c.close();
        }
        return out;
    }

    private Entry read(Cursor c) {
        Entry e = new Entry();
        e.id = c.getLong(c.getColumnIndexOrThrow("_id"));
        e.ts = c.getLong(c.getColumnIndexOrThrow("ts"));
        e.duration = c.getInt(c.getColumnIndexOrThrow("duration"));
        e.foreplay = c.getInt(c.getColumnIndexOrThrow("foreplay"));
        e.type = c.getString(c.getColumnIndexOrThrow("type"));
        e.positions = c.getString(c.getColumnIndexOrThrow("positions"));
        e.wet = c.getInt(c.getColumnIndexOrThrow("wet"));
        e.moodMe = c.getInt(c.getColumnIndexOrThrow("mood_me"));
        e.moodHer = c.getInt(c.getColumnIndexOrThrow("mood_her"));
        e.pleasureMe = c.getInt(c.getColumnIndexOrThrow("pleasure_me"));
        e.pleasureHer = c.getInt(c.getColumnIndexOrThrow("pleasure_her"));
        e.satisfMe = c.getInt(c.getColumnIndexOrThrow("satisf_me"));
        e.satisfHer = c.getInt(c.getColumnIndexOrThrow("satisf_her"));
        e.painMe = c.getInt(c.getColumnIndexOrThrow("pain_me"));
        e.painHer = c.getInt(c.getColumnIndexOrThrow("pain_her"));
        e.notes = c.getString(c.getColumnIndexOrThrow("notes"));
        return e;
    }

    public static class Stats {
        public int total, thisWeek, thisMonth;
        public double perWeek;       // moyenne sur les 8 dernières semaines
        public int avgDuration;      // minutes, sur les entrées renseignées
        public double avgSatisfMe, avgSatisfHer;
        public int[] last8weeks = new int[8]; // du plus ancien au plus récent
    }

    public Stats stats() {
        Stats s = new Stats();
        long now = System.currentTimeMillis();
        long wk = Ui.startOfWeek(now);
        long mo = Ui.startOfMonth(now);
        SQLiteDatabase db = getReadableDatabase();

        s.total = count(db, "SELECT COUNT(*) FROM entry");
        s.thisWeek = count(db, "SELECT COUNT(*) FROM entry WHERE ts>=" + wk);
        s.thisMonth = count(db, "SELECT COUNT(*) FROM entry WHERE ts>=" + mo);
        s.avgDuration = count(db, "SELECT COALESCE(ROUND(AVG(duration)),0) FROM entry WHERE duration>0");
        s.avgSatisfMe = avg(db, "SELECT AVG(satisf_me) FROM entry WHERE satisf_me>0");
        s.avgSatisfHer = avg(db, "SELECT AVG(satisf_her) FROM entry WHERE satisf_her>0");

        long weekMs = 7L * 24 * 3600 * 1000;
        int sum = 0;
        for (int i = 0; i < 8; i++) {
            long start = wk - (7 - i) * weekMs;
            long end = start + weekMs;
            int n = count(db, "SELECT COUNT(*) FROM entry WHERE ts>=" + start + " AND ts<" + end);
            s.last8weeks[i] = n;
            sum += n;
        }
        s.perWeek = sum / 8.0;
        return s;
    }

    private static int count(SQLiteDatabase db, String sql) {
        Cursor c = db.rawQuery(sql, null);
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    private static double avg(SQLiteDatabase db, String sql) {
        Cursor c = db.rawQuery(sql, null);
        try {
            return c.moveToFirst() ? c.getDouble(0) : 0;
        } finally {
            c.close();
        }
    }

    /** Export lisible de tout le carnet. */
    public String exportText() {
        SimpleDateFormat f = new SimpleDateFormat("EEEE d MMMM yyyy 'à' HH:mm", Locale.FRANCE);
        StringBuilder sb = new StringBuilder("Carnet intime — export\n\n");
        for (Entry e : all()) {
            sb.append("• ").append(f.format(new Date(e.ts))).append('\n');
            if (e.duration > 0) sb.append("  Durée : ").append(e.duration).append(" min\n");
            if (e.foreplay > 0) sb.append("  Préliminaires : ").append(e.foreplay).append(" min\n");
            if (e.type != null && !e.type.isEmpty()) sb.append("  Type : ").append(e.type).append('\n');
            if (e.positions != null && !e.positions.isEmpty())
                sb.append("  Positions : ").append(e.positions).append('\n');
            if (e.wet >= 0) sb.append("  Lubrification : ").append(e.wet == 1 ? "oui" : "non").append('\n');
            if (e.pleasureMe > 0) sb.append("  Plaisir (moi) : ").append(e.pleasureMe).append("/5\n");
            if (e.pleasureHer > 0) sb.append("  Plaisir (elle) : ").append(e.pleasureHer).append("/5\n");
            if (e.satisfMe > 0) sb.append("  Satisfaction (moi) : ").append(e.satisfMe).append("/5\n");
            if (e.satisfHer > 0) sb.append("  Satisfaction (elle) : ").append(e.satisfHer).append("/5\n");
            if (e.painHer > 0) sb.append("  Douleur (elle) : ").append(e.painHer).append("/5\n");
            if (e.painMe > 0) sb.append("  Douleur (moi) : ").append(e.painMe).append("/5\n");
            if (e.notes != null && !e.notes.isEmpty()) sb.append("  Notes : ").append(e.notes).append('\n');
            sb.append('\n');
        }
        return sb.toString();
    }
}
