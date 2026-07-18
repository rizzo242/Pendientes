package com.pedro.pendientes;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class EditActivity extends Activity {
    private String type;
    private MediaItem item;
    private EditText titleField;
    private EditText yearField;
    private EditText genreField;
    private EditText personField;
    private EditText platformField;
    private EditText synopsisField;
    private EditText posterField;
    private EditText trailerField;
    private EditText affinityField;
    private ImageView posterPreview;
    private int posterIndex;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.prepare(this);
        type = getIntent().getStringExtra("type");
        String id = getIntent().getStringExtra("itemId");
        item = Repository.find(this, type, id);
        if (item == null) {
            finish();
            return;
        }
        posterIndex = Math.max(0, item.posterOptions.indexOf(item.posterUrl));
        render();
    }

    private void render() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = Ui.vertical(this);
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        ImageButton back = Ui.iconButton(this, android.R.drawable.ic_media_previous, "Volver");
        back.setOnClickListener(v -> finish());
        toolbar.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 50), Ui.dp(this, 50)));
        TextView heading = Ui.text(this, "Editar ficha", 23, Ui.WHITE, true);
        toolbar.addView(heading, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Ui.margin(heading, 14, 0, 0, 0);
        root.addView(toolbar, Ui.matchWrap());

        posterPreview = new ImageView(this);
        posterPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ImageLoader.load(posterPreview, item.posterUrl);
        LinearLayout posterWrap = new LinearLayout(this);
        posterWrap.setGravity(Gravity.CENTER);
        posterWrap.addView(posterPreview, new LinearLayout.LayoutParams(Ui.dp(this, 180), Ui.dp(this, 270)));
        root.addView(posterWrap, Ui.matchWrap());
        Ui.margin(posterWrap, 0, 18, 0, 10);

        if (item.posterOptions.size() > 1) {
            Button another = Ui.button(this, "Cambiar cartel español", Ui.SURFACE_ALT);
            another.setOnClickListener(v -> nextPoster());
            root.addView(another, Ui.matchWrap());
            Ui.margin(another, 0, 0, 0, 20);
        }

        titleField = field(root, "TÍTULO EN ESPAÑA", item.title, false);
        yearField = field(root, "AÑO DE ESTRENO", item.year, false);
        yearField.setInputType(InputType.TYPE_CLASS_NUMBER);
        genreField = field(root, "GÉNERO", item.genre, false);
        personField = field(root,
                MediaItem.SERIES.equals(type) ? "CREADOR/A" : "DIRECTOR/A",
                item.person, false);
        if (MediaItem.SERIES.equals(type)) {
            platformField = field(root, "PLATAFORMA EN ESPAÑA", item.platform, false);
        }
        synopsisField = field(root, "SINOPSIS", item.synopsis, true);
        posterField = field(root, "ENLACE DEL CARTEL", item.posterUrl, false);
        trailerField = field(root, "ENLACE DEL TRÁILER", item.trailerUrl, false);
        affinityField = field(root, "ENLACE DE FILMAFFINITY", item.filmAffinityUrl, false);

        TextView note = Ui.text(this,
                "Puedes corregir cualquier dato automático. Los cambios solo afectan a tu lista.",
                13, Ui.MUTED, false);
        root.addView(note, Ui.matchWrap());
        Ui.margin(note, 2, 6, 2, 18);

        Button save = Ui.button(this, "Guardar cambios", Ui.RED);
        save.setOnClickListener(v -> save());
        root.addView(save, Ui.matchWrap());
        Ui.margin(save, 0, 0, 0, 18);

        setContentView(scroll);
    }

    private EditText field(LinearLayout root, String label, String value, boolean multiline) {
        TextView caption = Ui.text(this, label, 12, Ui.MUTED, true);
        caption.setLetterSpacing(0.08f);
        root.addView(caption, Ui.matchWrap());
        Ui.margin(caption, 2, 12, 0, 7);

        EditText field = new EditText(this);
        field.setText(value);
        field.setTextColor(Ui.WHITE);
        field.setHintTextColor(Ui.MUTED);
        field.setTextSize(16);
        field.setPadding(Ui.dp(this, 15), Ui.dp(this, 12), Ui.dp(this, 15), Ui.dp(this, 12));
        field.setBackground(Ui.bordered(Ui.SURFACE, Ui.SURFACE_ALT, Ui.dp(this, 13), Ui.dp(this, 1)));
        if (multiline) {
            field.setMinLines(5);
            field.setGravity(Gravity.TOP);
            field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE |
                    InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        } else {
            field.setSingleLine(true);
        }
        root.addView(field, Ui.matchWrap());
        return field;
    }

    private void nextPoster() {
        if (item.posterOptions.isEmpty()) return;
        posterIndex = (posterIndex + 1) % item.posterOptions.size();
        String url = item.posterOptions.get(posterIndex);
        item.posterUrl = url;
        posterField.setText(url);
        ImageLoader.load(posterPreview, url);
        Toast.makeText(this,
                "Cartel " + (posterIndex + 1) + " de " + item.posterOptions.size(),
                Toast.LENGTH_SHORT).show();
    }

    private void save() {
        String title = titleField.getText().toString().trim();
        if (title.isEmpty()) {
            titleField.setError("El título no puede quedar vacío");
            return;
        }
        item.title = title;
        item.year = yearField.getText().toString().trim();
        item.genre = genreField.getText().toString().trim();
        item.person = personField.getText().toString().trim();
        if (platformField != null) item.platform = platformField.getText().toString().trim();
        item.synopsis = synopsisField.getText().toString().trim();
        item.posterUrl = posterField.getText().toString().trim();
        item.trailerUrl = trailerField.getText().toString().trim();
        item.filmAffinityUrl = affinityField.getText().toString().trim();
        if (!item.posterUrl.isEmpty() && !item.posterOptions.contains(item.posterUrl)) {
            item.posterOptions.add(0, item.posterUrl);
        }
        Repository.update(this, item);
        Toast.makeText(this, "Ficha actualizada", Toast.LENGTH_SHORT).show();
        finish();
    }
}
