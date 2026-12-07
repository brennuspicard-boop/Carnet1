package fr.carnet;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int REQ_EDIT = 1, REQ_EXPORT = 2;
    private static final int MENU_EXPORT = 1;

    private final ArrayList<Db.Entry> items = new ArrayList<>();
    private BaseAdapter adapter;
    private LinearLayout header;
    private TextView empty;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.styleBar(this);
        setTitle("Carnet intime");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);

        header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        root.addView(header);

        FrameLayout frame = new FrameLayout(this);
        ListView list = new ListView(this);
        list.setDivider(null);
        adapter = new Adapter();
        list.setAdapter(adapter);
        list.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            public void onItemClick(android.widget.AdapterView<?> p, View v, int pos, long id) {
                edit(items.get(pos).id);
            }
        });
        frame.addView(list, new FrameLayout.LayoutParams(-1, -1));

        empty = new TextView(this);
        empty.setText("Aucune entrée pour l'instant.\nTouche « + » pour en ajouter une.");
        empty.setGravity(Gravity.CENTER);
        empty.setTextColor(Ui.SUB);
        empty.setPadding(Ui.dp(this, 32), 0, Ui.dp(this, 32), 0);
        frame.addView(empty, new FrameLayout.LayoutParams(-1, -1));

        root.addView(frame, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        items.clear();
        items.addAll(Db.get(this).all());
        empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.notifyDataSetChanged();
        buildHeader();
    }

    private void buildHeader() {
        header.removeAllViews();
        Db.Stats s = Db.get(this).stats();
        int p = Ui.dp(this, 12);

        LinearLayout tiles = new LinearLayout(this);
        tiles.setOrientation(LinearLayout.HORIZONTAL);
        tiles.setPadding(p, p, p, 0);
        tiles.addView(tile("Cette semaine", String.valueOf(s.thisWeek)));
        tiles.addView(tile("Ce mois", String.valueOf(s.thisMonth)));
        tiles.addView(tile("Par semaine", String.format(Locale.FRANCE, "%.1f", s.perWeek)));
        header.addView(tiles);

        LinearLayout tiles2 = new LinearLayout(this);
        tiles2.setOrientation(LinearLayout.HORIZONTAL);
        tiles2.setPadding(p, 0, p, 0);
        tiles2.addView(tile("Total", String.valueOf(s.total)));
        tiles2.addView(tile("Durée moy.", s.avgDuration > 0 ? s.avgDuration + " min" : "—"));
        String sat = s.avgSatisfHer > 0 || s.avgSatisfMe > 0
                ? String.format(Locale.FRANCE, "%.1f / %.1f", s.avgSatisfMe, s.avgSatisfHer) : "—";
        tiles2.addView(tile("Satisf. moi/elle", sat));
        header.addView(tiles2);

        if (s.total > 0) {
            TextView cap = new TextView(this);
            cap.setText("Fréquence des 8 dernières semaines");
            cap.setTextColor(Ui.SUB);
            cap.setTextSize(12);
            cap.setPadding(Ui.dp(this, 18), p, 0, 0);
            header.addView(cap);
            BarsView bars = new BarsView(this, s.last8weeks);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 80));
            blp.setMargins(p, Ui.dp(this, 4), p, p);
            bars.setLayoutParams(blp);
            header.addView(bars);
        }
    }

    private View tile(String label, String value) {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.round(Ui.CARD, Ui.dp(this, 12)));
        int p = Ui.dp(this, 10);
        t.setPadding(p, p, p, p);
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextColor(Ui.PRIMARY);
        v.setTextSize(20);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setGravity(Gravity.CENTER);
        t.addView(v);
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(Ui.SUB);
        l.setTextSize(11);
        l.setGravity(Gravity.CENTER);
        t.addView(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        int m = Ui.dp(this, 4);
        lp.setMargins(m, m, m, 0);
        t.setLayoutParams(lp);
        return t;
    }

    private static class BarsView extends View {
        private final int[] data;
        private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);

        BarsView(Activity a, int[] data) {
            super(a);
            this.data = data;
            bar.setColor(Ui.PRIMARY);
            txt.setColor(Ui.SUB);
            txt.setTextSize(Ui.dp(a, 10));
            txt.setTextAlign(Paint.Align.CENTER);
        }

        @Override
        protected void onDraw(Canvas c) {
            int max = 1;
            for (int v : data) max = Math.max(max, v);
            int n = data.length;
            float gap = getWidth() * 0.02f;
            float bw = (getWidth() - gap * (n - 1)) / n;
            float base = getHeight() - Ui.dp(getContext(), 14);
            for (int i = 0; i < n; i++) {
                float h = base * (data[i] / (float) max);
                float left = i * (bw + gap);
                c.drawRoundRect(left, base - h, left + bw, base, 6, 6, bar);
                c.drawText(String.valueOf(data[i]), left + bw / 2, getHeight() - Ui.dp(getContext(), 2), txt);
            }
        }
    }

    private class Adapter extends BaseAdapter {
        public int getCount() { return items.size(); }
        public Object getItem(int i) { return items.get(i); }
        public long getItemId(int i) { return items.get(i).id; }

        public View getView(int pos, View convert, ViewGroup parent) {
            Db.Entry e = items.get(pos);
            int p = Ui.dp(MainActivity.this, 14);
            LinearLayout row = new LinearLayout(MainActivity.this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackground(Ui.round(Ui.CARD, Ui.dp(MainActivity.this, 12)));
            row.setPadding(p, p, p, p);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
            int m = Ui.dp(MainActivity.this, 8);
            rlp.setMargins(m, m, m, 0);
            row.setLayoutParams(rlp);

            TextView title = new TextView(MainActivity.this);
            title.setText(Ui.date(e.ts) + " · " + Ui.time(e.ts));
            title.setTextColor(Ui.TEXT);
            title.setTextSize(15);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            row.addView(title);

            ArrayList<String> bits = new ArrayList<>();
            if (e.type != null && !e.type.isEmpty()) bits.add(e.type);
            if (e.duration > 0) bits.add(e.duration + " min");
            if (e.positions != null && !e.positions.isEmpty()) bits.add(e.positions);
            if (e.foreplay > 0) bits.add("prélim. " + e.foreplay + " min");
            if (e.pleasureHer > 0 || e.pleasureMe > 0)
                bits.add("plaisir " + stars(e.pleasureMe) + "/" + stars(e.pleasureHer));
            if (e.satisfHer > 0 || e.satisfMe > 0)
                bits.add("satisf. " + stars(e.satisfMe) + "/" + stars(e.satisfHer));
            if (e.painHer > 0 || e.painMe > 0)
                bits.add("douleur " + stars(e.painMe) + "/" + stars(e.painHer));
            if (!bits.isEmpty()) {
                TextView sub = new TextView(MainActivity.this);
                sub.setText(join(bits));
                sub.setTextColor(Ui.SUB);
                sub.setTextSize(13);
                sub.setPadding(0, Ui.dp(MainActivity.this, 3), 0, 0);
                row.addView(sub);
            }
            if (e.notes != null && !e.notes.isEmpty()) {
                TextView nt = new TextView(MainActivity.this);
                nt.setText(e.notes);
                nt.setTextColor(Ui.SUB);
                nt.setTextSize(13);
                nt.setMaxLines(2);
                nt.setPadding(0, Ui.dp(MainActivity.this, 3), 0, 0);
                row.addView(nt);
            }
            return row;
        }
    }

    private static String stars(int v) {
        return v > 0 ? v + "★" : "–";
    }

    private static String join(ArrayList<String> l) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < l.size(); i++) {
            if (i > 0) sb.append("  ·  ");
            sb.append(l.get(i));
        }
        return sb.toString();
    }

    private void edit(long id) {
        startActivityForResult(new Intent(this, EditActivity.class).putExtra("id", id), REQ_EDIT);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuItem add = menu.add(0, 0, 0, "Ajouter");
        add.setIcon(android.R.drawable.ic_input_add);
        add.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        menu.add(0, MENU_EXPORT, 1, "Exporter (.txt)");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == 0) {
            edit(0);
            return true;
        }
        if (item.getItemId() == MENU_EXPORT) {
            startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("text/plain")
                    .putExtra(Intent.EXTRA_TITLE, "carnet.txt"), REQ_EXPORT);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_EDIT && res == RESULT_OK) {
            reload();
        } else if (req == REQ_EXPORT && res == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                OutputStream out = getContentResolver().openOutputStream(uri);
                out.write(Db.get(this).exportText().getBytes(StandardCharsets.UTF_8));
                out.close();
                Toast.makeText(this, "Export terminé", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "Échec : " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }
}
