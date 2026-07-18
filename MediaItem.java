package com.pedro.pendientes;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class DetailActivity extends Activity {
    private String type;
    private String requestedItemId;
    private List<MediaItem> items = new ArrayList<>();
    private int index;
    private boolean reorderMode;
    private boolean synopsisOpen;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.prepare(this);
        type = getIntent().getStringExtra("type");
        if (!MediaItem.SERIES.equals(type)) type = MediaItem.MOVIE;
        requestedItemId = getIntent().getStringExtra("itemId");
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadItems();
        render();
    }

    private void loadItems() {
        String currentId = current() == null ? requestedItemId : current().id;
        items = Repository.getItems(this, type);
        index = Math.max(0, Math.min(index, Math.max(0, items.size() - 1)));
        if (currentId != null) {
            for (int i = 0; i < items.size(); i++) {
                if (currentId.equals(items.get(i).id)) {
                    index = i;
                    break;
                }
            }
        }
        requestedItemId = null;
    }

    private MediaItem current() {
        return items.isEmpty() || index < 0 || index >= items.size() ? null : items.get(index);
    }

    private void render() {
        LinearLayout root = Ui.vertical(this);
        root.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
        root.addView(toolbar(), Ui.matchWrap());

        if (items.isEmpty()) {
            renderEmpty(root);
            setContentView(root);
            return;
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        scroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        MediaItem item = current();
        TextView priority = Ui.text(this, "#" + (index + 1) + "  DE  " + items.size(), 15, Ui.BLACK, true);
        priority.setGravity(Gravity.CENTER);
        priority.setLetterSpacing(0.08f);
        priority.setBackground(Ui.rounded(Ui.GOLD, Ui.dp(this, 18)));
        content.addView(priority, new LinearLayout.LayoutParams(Ui.dp(this, 128), Ui.dp(this, 36)));
        Ui.margin(priority, 0, 18, 0, 14);

        ImageView poster = new ImageView(this);
        poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        poster.setClipToOutline(true);
        ImageLoader.load(poster, item.posterUrl);
        content.addView(poster, new LinearLayout.LayoutParams(Ui.dp(this, 270), Ui.dp(this, 405)));

        TextView title = Ui.text(this, item.title, 27, Ui.WHITE, true);
        title.setGravity(Gravity.CENTER);
        content.addView(title, Ui.matchWrap());
        Ui.margin(title, 4, 20, 4, 6);

        TextView meta = Ui.text(this, joinMeta(item.year, item.genre), 15, Ui.MUTED, false);
        meta.setGravity(Gravity.CENTER);
        content.addView(meta, Ui.matchWrap());

        String label = MediaItem.SERIES.equals(type) ? "CREACIÓN" : "DIRECCIÓN";
        content.addView(infoLine(label, item.person), Ui.matchWrap());
        if (MediaItem.SERIES.equals(type)) {
            content.addView(infoLine("DÓNDE VER", item.platform), Ui.matchWrap());
        }

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER);
        Button trailer = Ui.button(this, "Tráiler", Ui.RED);
        trailer.setOnClickListener(v -> openUrl(item.trailerUrl, "No hay tráiler disponible"));
        actions.addView(trailer, weightedWithMargins(0, 0, 5, 0));
        Button synopsis = Ui.button(this, "Sinopsis", Ui.SURFACE_ALT);
        actions.addView(synopsis, weightedWithMargins(5, 0, 5, 0));
        Button affinity = Ui.button(this, "FilmAffinity", Ui.SURFACE_ALT);
        affinity.setOnClickListener(v -> openUrl(item.filmAffinityUrl, "Falta el enlace de FilmAffinity"));
        actions.addView(affinity, weightedWithMargins(5, 0, 0, 0));
        content.addView(actions, Ui.matchWrap());
        Ui.margin(actions, 0, 24, 0, 0);

        TextView synopsisText = Ui.text(this,
                item.synopsis.isEmpty() ? "Sin sinopsis disponible." : item.synopsis,
                16, Ui.WHITE, false);
        synopsisText.setLineSpacing(0, 1.18f);
        synopsisText.setPadding(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18));
        synopsisText.setBackground(Ui.rounded(Ui.SURFACE, Ui.dp(this, 16)));
        synopsisText.setVisibility(synopsisOpen ? View.VISIBLE : View.GONE);
        content.addView(synopsisText, Ui.matchWrap());
        Ui.margin(synopsisText, 0, 12, 0, 28);
        synopsis.setOnClickListener(v -> {
            synopsisOpen = !synopsisOpen;
            synopsisText.setVisibility(synopsisOpen ? View.VISIBLE : View.GONE);
        });

        root.addView(navigation(), Ui.matchWrap());
        setContentView(root);
    }

    private LinearLayout toolbar() {
        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        ImageButton back = Ui.iconButton(this, android.R.drawable.ic_media_previous, "Volver");
        back.setOnClickListener(v -> finish());
        toolbar.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));

        TextView title = Ui.text(this,
                MediaItem.SERIES.equals(type) ? "SERIES" : "PELÍCULAS",
                19, Ui.WHITE, true);
        title.setLetterSpacing(0.1f);
        title.setGravity(Gravity.CENTER);
        toolbar.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        MediaItem item = current();
        ImageButton add = Ui.iconButton(this, android.R.drawable.ic_input_add, "Añadir");
        add.setOnClickListener(v -> openSearch());
        toolbar.addView(add, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));

        ImageButton edit = Ui.iconButton(this, android.R.drawable.ic_menu_edit, "Editar");
        edit.setEnabled(item != null);
        edit.setAlpha(item == null ? 0.35f : 1f);
        edit.setOnClickListener(v -> openEdit());
        LinearLayout.LayoutParams editParams = new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48));
        editParams.setMargins(Ui.dp(this, 8), 0, 0, 0);
        toolbar.addView(edit, editParams);

        ImageButton delete = Ui.iconButton(this, android.R.drawable.ic_menu_delete, "Eliminar");
        delete.setEnabled(item != null);
        delete.setAlpha(item == null ? 0.35f : 1f);
        delete.setOnClickListener(v -> confirmDelete());
        LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48));
        deleteParams.setMargins(Ui.dp(this, 8), 0, 0, 0);
        toolbar.addView(delete, deleteParams);
        return toolbar;
    }

    private void renderEmpty(LinearLayout root) {
        LinearLayout empty = new LinearLayout(this);
        empty.setOrientation(LinearLayout.VERTICAL);
        empty.setGravity(Gravity.CENTER);
        TextView icon = Ui.text(this, "＋", 64, Ui.RED, false);
        icon.setGravity(Gravity.CENTER);
        empty.addView(icon, Ui.matchWrap());
        TextView title = Ui.text(this,
                MediaItem.SERIES.equals(type) ? "Todavía no hay series" : "Todavía no hay películas",
                25, Ui.WHITE, true);
        title.setGravity(Gravity.CENTER);
        empty.addView(title, Ui.matchWrap());
        TextView text = Ui.text(this, "Añade el primer título a tu lista de prioridades.", 15, Ui.MUTED, false);
        text.setGravity(Gravity.CENTER);
        empty.addView(text, Ui.matchWrap());
        Ui.margin(text, 0, 8, 0, 24);
        Button add = Ui.button(this, "Buscar un título", Ui.RED);
        add.setOnClickListener(v -> openSearch());
        empty.addView(add, new LinearLayout.LayoutParams(Ui.dp(this, 220), Ui.dp(this, 54)));
        root.addView(empty, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
    }

    private LinearLayout infoLine(String label, String value) {
        LinearLayout line = new LinearLayout(this);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
        line.setBackground(Ui.rounded(Ui.SURFACE, Ui.dp(this, 14)));
        TextView key = Ui.text(this, label, 12, Ui.MUTED, true);
        key.setLetterSpacing(0.08f);
        line.addView(key, new LinearLayout.LayoutParams(Ui.dp(this, 105), ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView content = Ui.text(this, value.isEmpty() ? "Sin datos" : value, 15, Ui.WHITE, false);
        line.addView(content, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams params = Ui.matchWrap();
        params.setMargins(0, Ui.dp(this, 14), 0, 0);
        line.setLayoutParams(params);
        return line;
    }

    private LinearLayout navigation() {
        LinearLayout block = new LinearLayout(this);
        block.setOrientation(LinearLayout.VERTICAL);
        block.setPadding(0, Ui.dp(this, 10), 0, 0);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);

        Button left = Ui.button(this, "←", Ui.SURFACE_ALT);
        left.setTextSize(27);
        left.setContentDescription(reorderMode ? "Subir prioridad" : "Anterior");
        left.setEnabled(index > 0);
        left.setAlpha(index > 0 ? 1f : 0.35f);
        left.setOnClickListener(v -> arrow(-1));
        row.addView(left, new LinearLayout.LayoutParams(0, Ui.dp(this, 58), 1f));

        Button mode = Ui.button(this, reorderMode ? "✓  ORDENANDO" : "⇄  ORDENAR", reorderMode ? Ui.RED : Ui.SURFACE);
        mode.setOnClickListener(v -> {
            reorderMode = !reorderMode;
            synopsisOpen = false;
            render();
        });
        LinearLayout.LayoutParams modeParams = new LinearLayout.LayoutParams(Ui.dp(this, 160), Ui.dp(this, 58));
        modeParams.setMargins(Ui.dp(this, 10), 0, Ui.dp(this, 10), 0);
        row.addView(mode, modeParams);

        Button right = Ui.button(this, "→", Ui.SURFACE_ALT);
        right.setTextSize(27);
        right.setContentDescription(reorderMode ? "Bajar prioridad" : "Siguiente");
        right.setEnabled(index < items.size() - 1);
        right.setAlpha(index < items.size() - 1 ? 1f : 0.35f);
        right.setOnClickListener(v -> arrow(1));
        row.addView(right, new LinearLayout.LayoutParams(0, Ui.dp(this, 58), 1f));
        block.addView(row, Ui.matchWrap());

        TextView help = Ui.text(this,
                reorderMode ? "Las flechas cambian este título de posición" : "Las flechas recorren tu lista",
                12, reorderMode ? Ui.GOLD : Ui.MUTED, false);
        help.setGravity(Gravity.CENTER);
        block.addView(help, Ui.matchWrap());
        Ui.margin(help, 0, 7, 0, 0);
        return block;
    }

    private void arrow(int delta) {
        if (current() == null) return;
        synopsisOpen = false;
        if (reorderMode) {
            index = Repository.move(this, type, current().id, delta);
            items = Repository.getItems(this, type);
        } else {
            index = Math.max(0, Math.min(items.size() - 1, index + delta));
        }
        render();
    }

    private void confirmDelete() {
        MediaItem item = current();
        if (item == null) return;
        new AlertDialog.Builder(this)
                .setTitle("Eliminar de Pendientes")
                .setMessage("¿Quieres eliminar “" + item.title + "” de la lista?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar", (dialog, which) -> {
                    Repository.delete(this, type, item.id);
                    loadItems();
                    synopsisOpen = false;
                    render();
                })
                .show();
    }

    private void openSearch() {
        Intent intent = new Intent(this, SearchActivity.class);
        intent.putExtra("type", type);
        startActivity(intent);
    }

    private void openEdit() {
        MediaItem item = current();
        if (item == null) return;
        Intent intent = new Intent(this, EditActivity.class);
        intent.putExtra("type", type);
        intent.putExtra("itemId", item.id);
        startActivity(intent);
    }

    private void openUrl(String value, String fallback) {
        if (value == null || value.trim().isEmpty()) {
            Toast.makeText(this, fallback, Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(value)));
        } catch (Exception error) {
            Toast.makeText(this, "No se pudo abrir el enlace", Toast.LENGTH_SHORT).show();
        }
    }

    private String joinMeta(String year, String genre) {
        if (year.isEmpty()) return genre;
        if (genre.isEmpty()) return year;
        return year + "  ·  " + genre;
    }

    private LinearLayout.LayoutParams weightedWithMargins(int left, int top, int right, int bottom) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, Ui.dp(this, 52), 1f);
        params.setMargins(Ui.dp(this, left), Ui.dp(this, top), Ui.dp(this, right), Ui.dp(this, bottom));
        return params;
    }
}
