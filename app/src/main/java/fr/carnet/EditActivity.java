package fr.carnet;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;

import java.util.Calendar;

/** Ajouter ou modifier une entrée du carnet. */
public class EditActivity extends Activity {

    private static final String[] TYPES = {"Non renseigné", "Vaginale", "Anale", "Orale", "Autre / sans pénétration"};
    private static final String[] WET = {"Non renseigné", "Oui", "Non"};

    private Db.Entry e;
    private final Calendar cal = Calendar.getInstance();
    private Button dateBtn, timeBtn;
    private EditText duration, foreplay, positions, notes;
    private Spinner type, wet;
    private SeekBar moodMe, moodHer, pleasureMe, pleasureHer, satisfMe, satisfHer, painHer, painMe;
    private TextView moodMeLbl, moodHerLbl, pleasureMeLbl, pleasureHerLbl, satisfMeLbl, satisfHerLbl, painHerLbl, painMeLbl;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.styleBar(this);
        if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);

        long id = getIntent().getLongExtra("id", 0);
        if (id > 0) {
            e = Db.get(this).get(id);
            setTitle("Modifier");
        }
        if (e == null) {
            e = new Db.Entry();
            e.ts = System.currentTimeMillis();
            setTitle("Nouvelle entrée");
        }
        cal.setTimeInMillis(e.ts);

        int p = Ui.dp(this, 16);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(p, p, p, p);
        sv.addView(root);

        root.addView(label("Quand"));
        LinearLayout when = new LinearLayout(this);
        when.setOrientation(LinearLayout.HORIZONTAL);
        dateBtn = new Button(this);
        timeBtn = new Button(this);
        when.addView(dateBtn, new LinearLayout.LayoutParams(0, -2, 2));
        when.addView(timeBtn, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(when);
        dateBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { pickDate(); }
        });
        timeBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { pickTime(); }
        });
        refreshWhen();

        root.addView(label("Durée (minutes)"));
        duration = new EditText(this);
        duration.setInputType(InputType.TYPE_CLASS_NUMBER);
        duration.setHint("ex. 25");
        if (e.duration > 0) duration.setText(String.valueOf(e.duration));
        root.addView(duration);

        root.addView(label("Préliminaires (minutes)"));
        foreplay = new EditText(this);
        foreplay.setInputType(InputType.TYPE_CLASS_NUMBER);
        foreplay.setHint("ex. 15");
        if (e.foreplay > 0) foreplay.setText(String.valueOf(e.foreplay));
        root.addView(foreplay);

        root.addView(label("Type de rapport"));
        type = spinner(TYPES);
        type.setSelection(typeIndex(e.type));
        root.addView(type);

        root.addView(label("Positions"));
        positions = new EditText(this);
        positions.setHint("texte libre, ex. missionnaire, levrette…");
        if (e.positions != null) positions.setText(e.positions);
        root.addView(positions);

        root.addView(label("Lubrification (elle)"));
        wet = spinner(WET);
        wet.setSelection(e.wet == 1 ? 1 : e.wet == 0 ? 2 : 0);
        root.addView(wet);

        moodMeLbl = label("");
        root.addView(moodMeLbl);
        moodMe = rating(e.moodMe, moodMeLbl, "Humeur (moi)");
        root.addView(moodMe);

        moodHerLbl = label("");
        root.addView(moodHerLbl);
        moodHer = rating(e.moodHer, moodHerLbl, "Humeur (elle)");
        root.addView(moodHer);

        pleasureMeLbl = label("");
        root.addView(pleasureMeLbl);
        pleasureMe = rating(e.pleasureMe, pleasureMeLbl, "Plaisir (moi)");
        root.addView(pleasureMe);

        pleasureHerLbl = label("");
        root.addView(pleasureHerLbl);
        pleasureHer = rating(e.pleasureHer, pleasureHerLbl, "Plaisir (elle)");
        root.addView(pleasureHer);

        satisfMeLbl = label("");
        root.addView(satisfMeLbl);
        satisfMe = rating(e.satisfMe, satisfMeLbl, "Satisfaction (moi)");
        root.addView(satisfMe);

        satisfHerLbl = label("");
        root.addView(satisfHerLbl);
        satisfHer = rating(e.satisfHer, satisfHerLbl, "Satisfaction (elle)");
        root.addView(satisfHer);

        painHerLbl = label("");
        root.addView(painHerLbl);
        painHer = rating(e.painHer, painHerLbl, "Douleur (elle)");
        root.addView(painHer);

        painMeLbl = label("");
        root.addView(painMeLbl);
        painMe = rating(e.painMe, painMeLbl, "Douleur (moi)");
        root.addView(painMe);

        root.addView(label("Notes"));
        notes = new EditText(this);
        notes.setHint("ce que vous voulez retenir…");
        notes.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        notes.setMinLines(2);
        notes.setGravity(Gravity.TOP);
        if (e.notes != null) notes.setText(e.notes);
        root.addView(notes);

        Button save = new Button(this);
        save.setText("Enregistrer");
        save.setBackground(Ui.round(Ui.PRIMARY, Ui.dp(this, 24)));
        save.setTextColor(0xFFFFFFFF);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.setMargins(0, Ui.dp(this, 20), 0, 0);
        save.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { save(); }
        });
        root.addView(save, slp);

        setContentView(sv);
    }

    private TextView label(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(Ui.SUB);
        t.setTextSize(13);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 2));
        return t;
    }

    private Spinner spinner(String[] items) {
        Spinner s = new Spinner(this);
        ArrayAdapter<String> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, items);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(a);
        return s;
    }

    private SeekBar rating(int value, final TextView lbl, final String name) {
        final SeekBar sb = new SeekBar(this);
        sb.setMax(5);
        sb.setProgress(value);
        lbl.setText(name + " : " + ratingText(value));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean u) {
                lbl.setText(name + " : " + ratingText(v));
            }
            public void onStartTrackingTouch(SeekBar s) { }
            public void onStopTrackingTouch(SeekBar s) { }
        });
        return sb;
    }

    private static String ratingText(int v) {
        if (v <= 0) return "non renseigné";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 5; i++) sb.append(i < v ? '★' : '☆');
        return sb.toString();
    }

    private static int typeIndex(String t) {
        if (t == null) return 0;
        for (int i = 0; i < TYPES.length; i++) if (TYPES[i].equals(t)) return i;
        return 0;
    }

    private void refreshWhen() {
        dateBtn.setText(Ui.date(cal.getTimeInMillis()));
        timeBtn.setText(Ui.time(cal.getTimeInMillis()));
    }

    private void pickDate() {
        new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
            public void onDateSet(android.widget.DatePicker view, int y, int m, int d) {
                cal.set(Calendar.YEAR, y);
                cal.set(Calendar.MONTH, m);
                cal.set(Calendar.DAY_OF_MONTH, d);
                refreshWhen();
            }
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void pickTime() {
        new TimePickerDialog(this, new TimePickerDialog.OnTimeSetListener() {
            public void onTimeSet(android.widget.TimePicker view, int h, int min) {
                cal.set(Calendar.HOUR_OF_DAY, h);
                cal.set(Calendar.MINUTE, min);
                refreshWhen();
            }
        }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show();
    }

    private void save() {
        e.ts = cal.getTimeInMillis();
        String d = duration.getText().toString().trim();
        e.duration = d.isEmpty() ? 0 : safeInt(d);
        String fp = foreplay.getText().toString().trim();
        e.foreplay = fp.isEmpty() ? 0 : safeInt(fp);
        int ti = type.getSelectedItemPosition();
        e.type = ti == 0 ? null : TYPES[ti];
        e.positions = positions.getText().toString().trim();
        int wi = wet.getSelectedItemPosition();
        e.wet = wi == 1 ? 1 : wi == 2 ? 0 : -1;
        e.moodMe = moodMe.getProgress();
        e.moodHer = moodHer.getProgress();
        e.pleasureMe = pleasureMe.getProgress();
        e.pleasureHer = pleasureHer.getProgress();
        e.satisfMe = satisfMe.getProgress();
        e.satisfHer = satisfHer.getProgress();
        e.painHer = painHer.getProgress();
        e.painMe = painMe.getProgress();
        e.notes = notes.getText().toString().trim();
        Db.get(this).save(e);
        setResult(RESULT_OK);
        finish();
    }

    private static int safeInt(String s) {
        try {
            return Integer.parseInt(s);
        } catch (Exception e) {
            return 0;
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        if (e != null && e.id > 0) menu.add(0, 1, 0, "Supprimer");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        if (item.getItemId() == 1) {
            new AlertDialog.Builder(this)
                    .setTitle("Supprimer cette entrée ?")
                    .setNegativeButton("Annuler", null)
                    .setPositiveButton("Supprimer", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int w) {
                            Db.get(EditActivity.this).delete(e.id);
                            setResult(RESULT_OK);
                            finish();
                        }
                    }).show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
