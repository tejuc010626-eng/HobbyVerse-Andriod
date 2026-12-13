package com.example.hobbyverse.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.PopupMenu;

import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hobbyverse.R;
import com.example.hobbyverse.adapters.HobbyGridAdapter;
import com.example.hobbyverse.database.HobbyDao;
import com.example.hobbyverse.models.Hobby;
import com.example.hobbyverse.utils.CategoryUtils;
import com.example.hobbyverse.utils.HobbyActions;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

/** My Hobbies: searchable, filterable two-column photo grid. */
public class HobbiesActivity extends BaseNavActivity implements HobbyGridAdapter.Listener {

    private HobbyDao hobbyDao;
    private HobbyGridAdapter adapter;
    private TextInputEditText etSearch;
    private RecyclerView rvHobbies;
    private View emptyState, btnEmptyAdd;
    private String selectedCategory = null;

    @Override
    protected int getNavItemId() {
        return R.id.nav_hobbies;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hobbies);
        setupBottomNav();
        setHeader(R.string.title_hobbies, R.string.subtitle_hobbies);

        hobbyDao = new HobbyDao(this);
        etSearch = findViewById(R.id.etSearch);
        rvHobbies = findViewById(R.id.rvHobbies);
        emptyState = findViewById(R.id.emptyState);
        btnEmptyAdd = findViewById(R.id.btnEmptyAdd);

        adapter = new HobbyGridAdapter(this);
        rvHobbies.setLayoutManager(new GridLayoutManager(this, 2));
        rvHobbies.setNestedScrollingEnabled(false);
        rvHobbies.setAdapter(adapter);

        buildCategoryChips();

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                reload();
            }
        });

        View.OnClickListener add = v -> startActivity(new Intent(this, AddEditHobbyActivity.class));
        findViewById(R.id.fabAddHobby).setOnClickListener(add);
        btnEmptyAdd.setOnClickListener(add);
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    @Override
    protected void onNavReselected() {
        ((NestedScrollView) findViewById(R.id.scrollHobbies)).smoothScrollTo(0, 0);
    }

    private void buildCategoryChips() {
        ChipGroup group = findViewById(R.id.chipGroupCategories);
        Chip all = addChip(group, getString(R.string.filter_all), null);
        for (String category : CategoryUtils.CATEGORIES) addChip(group, category, category);
        group.check(all.getId());
        group.setOnCheckedStateChangeListener((g, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            Chip chip = g.findViewById(checkedIds.get(0));
            selectedCategory = chip == null ? null : (String) chip.getTag();
            reload();
        });
    }

    private Chip addChip(ChipGroup group, String label, String category) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.view_filter_chip, group, false);
        chip.setId(View.generateViewId());
        chip.setText(label);
        chip.setTag(category);
        group.addView(chip);
        return chip;
    }

    private void reload() {
        Editable text = etSearch.getText();
        String query = text == null ? null : text.toString();
        List<Hobby> hobbies = hobbyDao.getAll(query, selectedCategory);
        adapter.submit(hobbies);

        boolean empty = hobbies.isEmpty();
        rvHobbies.setVisibility(empty ? View.GONE : View.VISIBLE);
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            boolean noHobbiesAtAll = hobbyDao.count() == 0;
            if (noHobbiesAtAll) {
                setEmptyState(R.drawable.ic_hobbies, R.string.empty_hobbies_title, R.string.empty_hobbies_body);
            } else {
                setEmptyState(R.drawable.ic_search, R.string.empty_nomatch_title, R.string.empty_nomatch_body);
            }
            btnEmptyAdd.setVisibility(noHobbiesAtAll ? View.VISIBLE : View.GONE);
        } else {
            btnEmptyAdd.setVisibility(View.GONE);
        }
    }

    @Override
    public void onHobbyClick(Hobby hobby) {
        startActivity(new Intent(this, HobbyDetailsActivity.class)
                .putExtra(HobbyDetailsActivity.EXTRA_HOBBY_ID, hobby.getId()));
    }

    @Override
    public void onHobbyLongClick(Hobby hobby, View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, 1, 0, R.string.menu_edit);
        menu.getMenu().add(0, 2, 1, R.string.menu_delete);
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) {
                startActivity(new Intent(this, AddEditHobbyActivity.class)
                        .putExtra(AddEditHobbyActivity.EXTRA_HOBBY_ID, hobby.getId()));
            } else {
                HobbyActions.confirmDelete(this, hobby, this::reload);
            }
            return true;
        });
        menu.show();
    }
}
