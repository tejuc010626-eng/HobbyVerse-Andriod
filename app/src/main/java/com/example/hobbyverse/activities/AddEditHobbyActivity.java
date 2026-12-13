package com.example.hobbyverse.activities;

import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.hobbyverse.R;
import com.example.hobbyverse.database.HobbyDao;
import com.example.hobbyverse.models.Hobby;
import com.example.hobbyverse.utils.CategoryUtils;
import com.example.hobbyverse.utils.DateUtils;
import com.example.hobbyverse.utils.ImageUtils;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Create or edit a hobby. Pass EXTRA_HOBBY_ID to edit. */
public class AddEditHobbyActivity extends AppCompatActivity {

    public static final String EXTRA_HOBBY_ID = "hobby_id";

    private static final String KEY_CURRENT_COVER = "current_cover";
    private static final String KEY_START_DATE = "start_date";
    private static final int MAX_NAME = 40;

    private TextInputLayout tilName, tilCategory, tilWeeklyGoal, tilStartDate;
    private TextInputEditText etName, etDescription, etWeeklyGoal, etLearningGoal, etStartDate;
    private MaterialAutoCompleteTextView actCategory;
    private ImageView imgCoverPreview;
    private View coverEmpty, coverActions, progressImport;

    private HobbyDao hobbyDao;
    private Hobby editing;            // null when creating
    private String originalCover;     // cover stored in DB before this edit
    private String currentCover;      // cover that will be saved
    private String startDate;         // yyyy-MM-dd
    private boolean importing;
    private boolean saved;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickImage =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::onImagePicked);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_hobby);
        hobbyDao = new HobbyDao(this);

        tilName = findViewById(R.id.tilName);
        tilCategory = findViewById(R.id.tilCategory);
        tilWeeklyGoal = findViewById(R.id.tilWeeklyGoal);
        tilStartDate = findViewById(R.id.tilStartDate);
        etName = findViewById(R.id.etName);
        etDescription = findViewById(R.id.etDescription);
        etWeeklyGoal = findViewById(R.id.etWeeklyGoal);
        etLearningGoal = findViewById(R.id.etLearningGoal);
        etStartDate = findViewById(R.id.etStartDate);
        actCategory = findViewById(R.id.actCategory);
        imgCoverPreview = findViewById(R.id.imgCoverPreview);
        coverEmpty = findViewById(R.id.coverEmpty);
        coverActions = findViewById(R.id.coverActions);
        progressImport = findViewById(R.id.progressImport);

        actCategory.setSimpleItems(CategoryUtils.CATEGORIES);
        actCategory.setOnItemClickListener((parent, view, position, id) -> {
            tilCategory.setError(null);
            refreshCover();
        });

        long hobbyId = getIntent().getLongExtra(EXTRA_HOBBY_ID, -1);
        if (hobbyId > 0) {
            editing = hobbyDao.getById(hobbyId);
            if (editing == null) {
                Toast.makeText(this, R.string.hobby_not_found, Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            ((TextView) findViewById(R.id.tvFormTitle)).setText(R.string.title_edit_hobby);
            originalCover = editing.getCoverImage();
        }

        if (savedInstanceState != null) {
            currentCover = savedInstanceState.getString(KEY_CURRENT_COVER);
            startDate = savedInstanceState.getString(KEY_START_DATE);
        } else if (editing != null) {
            currentCover = originalCover;
            startDate = editing.getStartDate();
            etName.setText(editing.getName());
            actCategory.setText(editing.getCategory(), false);
            etDescription.setText(editing.getDescription());
            etWeeklyGoal.setText(DateUtils.formatHours(editing.getWeeklyGoalMinutes() * 60L));
            etLearningGoal.setText(editing.getLearningGoal());
        } else {
            startDate = DateUtils.today();
        }
        etStartDate.setText(DateUtils.formatDisplay(startDate));
        refreshCover();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnCancel).setOnClickListener(v -> finish());
        findViewById(R.id.btnSave).setOnClickListener(v -> save());
        findViewById(R.id.coverPicker).setOnClickListener(v -> launchPicker());
        findViewById(R.id.btnChangePhoto).setOnClickListener(v -> launchPicker());
        findViewById(R.id.btnRemovePhoto).setOnClickListener(v -> {
            discardIfNew(currentCover);
            currentCover = null;
            refreshCover();
        });
        etStartDate.setOnClickListener(v -> showDatePicker());
        tilStartDate.setEndIconOnClickListener(v -> showDatePicker());

        clearErrorOnEdit(etName, tilName);
        clearErrorOnEdit(etWeeklyGoal, tilWeeklyGoal);
    }

    /** Removes a field's validation error as soon as the user edits it. */
    private static void clearErrorOnEdit(TextInputEditText field, TextInputLayout layout) {
        field.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (layout.getError() != null) layout.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_CURRENT_COVER, currentCover);
        outState.putString(KEY_START_DATE, startDate);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Leaving without saving: remove a photograph imported during this visit.
        if (isFinishing() && !saved) discardIfNew(currentCover);
    }

    // ------------------------------------------------------------------ photo

    private void launchPicker() {
        if (importing) return;
        pickImage.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void onImagePicked(Uri uri) {
        if (uri == null) return;
        setImporting(true);
        ImageUtils.importImage(this, uri, path -> {
            setImporting(false);
            if (isFinishing() || isDestroyed()) {
                if (path != null) ImageUtils.delete(this, path);
                return;
            }
            if (path == null) {
                Toast.makeText(this, R.string.toast_image_failed, Toast.LENGTH_LONG).show();
                return;
            }
            discardIfNew(currentCover);
            currentCover = path;
            refreshCover();
        });
    }

    /** Deletes the file only if it was imported in this session (not the saved original). */
    private void discardIfNew(String path) {
        if (path != null && !path.equals(originalCover)) ImageUtils.delete(this, path);
    }

    private void setImporting(boolean value) {
        importing = value;
        progressImport.setVisibility(value ? View.VISIBLE : View.GONE);
        if (value) coverEmpty.setVisibility(View.GONE);
        findViewById(R.id.btnSave).setEnabled(!value);
    }

    private void refreshCover() {
        boolean hasImage = ImageUtils.exists(currentCover);
        imgCoverPreview.setVisibility(hasImage ? View.VISIBLE : View.GONE);
        coverEmpty.setVisibility(hasImage || importing ? View.GONE : View.VISIBLE);
        coverActions.setVisibility(hasImage ? View.VISIBLE : View.GONE);
        if (hasImage) ImageUtils.load(imgCoverPreview, currentCover, selectedCategory(), 900);
    }

    // ------------------------------------------------------------------ date

    private void showDatePicker() {
        if (getSupportFragmentManager().findFragmentByTag("start_date") != null) return;
        SimpleDateFormat utc = utcFormat();
        long selection = MaterialDatePicker.todayInUtcMilliseconds();
        try {
            Date d = utc.parse(startDate);
            if (d != null) selection = d.getTime();
        } catch (ParseException | NullPointerException ignored) {
            // fall back to today
        }
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.hint_start_date)
                .setSelection(selection)
                .setCalendarConstraints(new CalendarConstraints.Builder()
                        .setValidator(DateValidatorPointBackward.now())
                        .build())
                .build();
        picker.addOnPositiveButtonClickListener(millis -> {
            startDate = utcFormat().format(new Date(millis));
            etStartDate.setText(DateUtils.formatDisplay(startDate));
            tilStartDate.setError(null);
        });
        picker.show(getSupportFragmentManager(), "start_date");
    }

    /** MaterialDatePicker works in UTC midnight milliseconds. */
    private static SimpleDateFormat utcFormat() {
        SimpleDateFormat f = new SimpleDateFormat(DateUtils.DB_PATTERN, Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return f;
    }

    // ------------------------------------------------------------------ save

    private String selectedCategory() {
        return actCategory.getText() == null ? null : actCategory.getText().toString();
    }

    private static String text(TextInputEditText et) {
        Editable e = et.getText();
        return e == null ? "" : e.toString().trim();
    }

    private void save() {
        if (importing) return;
        boolean valid = true;

        String name = text(etName);
        if (name.isEmpty()) {
            tilName.setError(getString(R.string.err_name_required));
            valid = false;
        } else if (name.length() > MAX_NAME) {
            tilName.setError(getString(R.string.err_name_long));
            valid = false;
        } else {
            tilName.setError(null);
        }

        String category = selectedCategory();
        if (!CategoryUtils.isValid(category)) {
            tilCategory.setError(getString(R.string.err_category));
            valid = false;
        } else {
            tilCategory.setError(null);
        }

        int weeklyMinutes = 0;
        String goalText = text(etWeeklyGoal).replace(',', '.');
        if (goalText.isEmpty()) {
            tilWeeklyGoal.setError(getString(R.string.err_goal_required));
            valid = false;
        } else {
            try {
                double hours = Double.parseDouble(goalText);
                if (hours < 0.5 || hours > 100) {
                    tilWeeklyGoal.setError(getString(R.string.err_goal_range));
                    valid = false;
                } else {
                    weeklyMinutes = (int) Math.round(hours * 60);
                    tilWeeklyGoal.setError(null);
                }
            } catch (NumberFormatException e) {
                tilWeeklyGoal.setError(getString(R.string.err_goal_range));
                valid = false;
            }
        }

        if (!DateUtils.isValid(startDate)) {
            tilStartDate.setError(getString(R.string.err_date));
            valid = false;
        } else if (DateUtils.daysBetween(DateUtils.today(), startDate) > 0) {
            tilStartDate.setError(getString(R.string.err_date_future));
            valid = false;
        } else {
            tilStartDate.setError(null);
        }

        if (!valid) return;

        Hobby hobby = editing != null ? editing : new Hobby();
        hobby.setName(name);
        hobby.setCategory(category);
        String description = text(etDescription);
        hobby.setDescription(description.isEmpty() ? null : description);
        hobby.setWeeklyGoalMinutes(weeklyMinutes);
        String learning = text(etLearningGoal);
        hobby.setLearningGoal(learning.isEmpty() ? null : learning);
        hobby.setStartDate(startDate);
        hobby.setCoverImage(currentCover);

        boolean ok = editing != null ? hobbyDao.update(hobby) : hobbyDao.insert(hobby) > 0;
        if (!ok) {
            Toast.makeText(this, R.string.toast_save_failed, Toast.LENGTH_SHORT).show();
            return;
        }
        saved = true;
        // The previous cover was replaced or removed: delete the old file.
        if (originalCover != null && !originalCover.equals(currentCover)) {
            ImageUtils.delete(this, originalCover);
        }
        Toast.makeText(this, R.string.toast_hobby_saved, Toast.LENGTH_SHORT).show();
        finish();
    }
}
