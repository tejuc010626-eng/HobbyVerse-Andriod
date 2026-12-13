package com.example.hobbyverse.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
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
import com.example.hobbyverse.database.JournalDao;
import com.example.hobbyverse.models.Hobby;
import com.example.hobbyverse.models.JournalEntry;
import com.example.hobbyverse.utils.DatePickerHelper;
import com.example.hobbyverse.utils.DateUtils;
import com.example.hobbyverse.utils.ImageUtils;
import com.example.hobbyverse.utils.RewardManager;
import com.example.hobbyverse.utils.RewardNotice;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;

/**
 * Create or edit a progress journal entry: optional photograph, hobby, title,
 * progress label, date and notes. Photos are copied into app storage; only the path is saved.
 */
public class AddEditJournalActivity extends AppCompatActivity {

    public static final String EXTRA_ENTRY_ID = "entry_id";
    public static final String EXTRA_HOBBY_ID = "hobby_id";

    private static final String KEY_PHOTO = "current_photo";
    private static final String KEY_DATE = "entry_date";
    private static final String KEY_HOBBY = "hobby_id";

    private JournalEntry editing;          // null when creating
    private List<Hobby> hobbies;
    private Hobby selectedHobby;
    private String originalPhoto;          // photo stored in the DB before this edit
    private String currentPhoto;           // photo that will be saved
    private String entryDate;
    private boolean importing;
    private boolean saved;

    private ImageView imgPreview;
    private View photoEmpty, photoActions, progressImport;
    private TextInputLayout tilHobby, tilTitle, tilEntryDate;
    private TextInputEditText etTitle, etDescription, etEntryDate;
    private MaterialAutoCompleteTextView actHobby;
    private ChipGroup chipGroupStatus;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickImage =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::onImagePicked);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_journal);

        hobbies = new HobbyDao(this).getAll();
        if (hobbies.isEmpty()) {
            Toast.makeText(this, R.string.journal_need_hobby, Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, AddEditHobbyActivity.class));
            finish();
            return;
        }

        imgPreview = findViewById(R.id.imgPhotoPreview);
        photoEmpty = findViewById(R.id.photoEmpty);
        photoActions = findViewById(R.id.photoActions);
        progressImport = findViewById(R.id.progressImport);
        tilHobby = findViewById(R.id.tilHobby);
        tilTitle = findViewById(R.id.tilTitle);
        tilEntryDate = findViewById(R.id.tilEntryDate);
        etTitle = findViewById(R.id.etTitle);
        etDescription = findViewById(R.id.etDescription);
        etEntryDate = findViewById(R.id.etEntryDate);
        actHobby = findViewById(R.id.actHobby);
        chipGroupStatus = findViewById(R.id.chipGroupStatus);

        long entryId = getIntent().getLongExtra(EXTRA_ENTRY_ID, -1);
        if (entryId > 0) {
            editing = new JournalDao(this).getById(entryId);
            if (editing == null) {
                Toast.makeText(this, R.string.entry_not_found, Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            ((TextView) findViewById(R.id.tvFormTitle)).setText(R.string.title_edit_entry);
        }

        // Initial values: saved state > existing entry > defaults.
        String status = JournalEntry.STATUS_IN_PROGRESS;
        long hobbyId = getIntent().getLongExtra(EXTRA_HOBBY_ID, -1);
        if (editing != null) {
            originalPhoto = editing.getImagePath();
            currentPhoto = originalPhoto;
            entryDate = editing.getEntryDate();
            hobbyId = editing.getHobbyId();
            status = editing.getProgressStatus();
            etTitle.setText(editing.getTitle());
            etDescription.setText(editing.getDescription());
        } else {
            entryDate = DateUtils.today();
        }
        if (savedInstanceState != null) {
            currentPhoto = savedInstanceState.getString(KEY_PHOTO);
            entryDate = savedInstanceState.getString(KEY_DATE, entryDate);
            hobbyId = savedInstanceState.getLong(KEY_HOBBY, hobbyId);
        }

        selectedHobby = findHobby(hobbyId);
        if (selectedHobby == null && hobbies.size() == 1) selectedHobby = hobbies.get(0);
        String[] names = new String[hobbies.size()];
        for (int i = 0; i < names.length; i++) names[i] = hobbies.get(i).getName();
        actHobby.setSimpleItems(names);
        if (selectedHobby != null) actHobby.setText(selectedHobby.getName(), false);
        actHobby.setOnItemClickListener((parent, view, position, id) -> {
            selectedHobby = hobbies.get(position);
            tilHobby.setError(null);
            refreshPhoto();   // placeholder colours follow the hobby's category
        });

        buildStatusChips(status);
        etEntryDate.setText(DateUtils.formatDisplay(entryDate));
        refreshPhoto();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnCancel).setOnClickListener(v -> finish());
        findViewById(R.id.btnSave).setOnClickListener(v -> save());
        findViewById(R.id.photoPicker).setOnClickListener(v -> launchPicker());
        findViewById(R.id.btnChangePhoto).setOnClickListener(v -> launchPicker());
        findViewById(R.id.btnRemovePhoto).setOnClickListener(v -> {
            discardIfNew(currentPhoto);
            currentPhoto = null;
            refreshPhoto();
        });
        View.OnClickListener pickDate = v -> DatePickerHelper.showPastDatePicker(this,
                R.string.hint_entry_date, entryDate, date -> {
                    entryDate = date;
                    tilEntryDate.setError(null);
                    etEntryDate.setText(DateUtils.formatDisplay(date));
                });
        etEntryDate.setOnClickListener(pickDate);
        tilEntryDate.setEndIconOnClickListener(pickDate);

        etTitle.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (tilTitle.getError() != null) tilTitle.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void buildStatusChips(String selected) {
        for (String status : JournalEntry.STATUSES) {
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.view_filter_chip, chipGroupStatus, false);
            chip.setId(View.generateViewId());
            chip.setText(status);
            chip.setTag(status);
            chipGroupStatus.addView(chip);
            if (status.equals(selected)) chipGroupStatus.check(chip.getId());
        }
        if (chipGroupStatus.getCheckedChipId() == View.NO_ID) {
            chipGroupStatus.check(chipGroupStatus.getChildAt(1).getId());
        }
    }

    private String selectedStatus() {
        Chip chip = chipGroupStatus.findViewById(chipGroupStatus.getCheckedChipId());
        return chip == null ? JournalEntry.STATUS_IN_PROGRESS : (String) chip.getTag();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_PHOTO, currentPhoto);
        outState.putString(KEY_DATE, entryDate);
        if (selectedHobby != null) outState.putLong(KEY_HOBBY, selectedHobby.getId());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Leaving without saving: remove a photograph imported during this visit.
        if (isFinishing() && !saved) discardIfNew(currentPhoto);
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
            discardIfNew(currentPhoto);
            currentPhoto = path;
            refreshPhoto();
        });
    }

    private void discardIfNew(String path) {
        if (path != null && !path.equals(originalPhoto)) ImageUtils.delete(this, path);
    }

    private void setImporting(boolean value) {
        importing = value;
        progressImport.setVisibility(value ? View.VISIBLE : View.GONE);
        if (value) photoEmpty.setVisibility(View.GONE);
        findViewById(R.id.btnSave).setEnabled(!value);
    }

    private void refreshPhoto() {
        boolean hasImage = ImageUtils.exists(currentPhoto);
        imgPreview.setVisibility(hasImage ? View.VISIBLE : View.GONE);
        photoEmpty.setVisibility(hasImage || importing ? View.GONE : View.VISIBLE);
        photoActions.setVisibility(hasImage ? View.VISIBLE : View.GONE);
        if (hasImage) {
            ImageUtils.load(imgPreview, currentPhoto,
                    selectedHobby == null ? null : selectedHobby.getCategory(), 900);
        }
    }

    // ------------------------------------------------------------------ save

    private void save() {
        if (importing) return;
        String title = etTitle.getText() == null ? "" : etTitle.getText().toString().trim();
        String description = etDescription.getText() == null ? "" : etDescription.getText().toString().trim();

        boolean valid = true;
        if (selectedHobby == null) {
            tilHobby.setError(getString(R.string.err_hobby_required));
            valid = false;
        }
        if (title.isEmpty()) {
            tilTitle.setError(getString(R.string.err_title_required));
            valid = false;
        } else if (title.length() > 60) {
            tilTitle.setError(getString(R.string.err_title_long));
            valid = false;
        }
        if (!DateUtils.isValid(entryDate) || DateUtils.daysBetween(DateUtils.today(), entryDate) > 0) {
            tilEntryDate.setError(getString(R.string.err_entry_date));
            valid = false;
        }
        if (!valid) return;

        JournalEntry entry = editing != null ? editing : new JournalEntry();
        boolean wasCompleted = editing != null && JournalEntry.STATUS_COMPLETED.equals(editing.getProgressStatus());
        entry.setHobbyId(selectedHobby.getId());
        entry.setTitle(title);
        entry.setDescription(TextUtils.isEmpty(description) ? null : description);
        entry.setImagePath(ImageUtils.exists(currentPhoto) ? currentPhoto : null);
        entry.setProgressStatus(selectedStatus());
        entry.setEntryDate(entryDate);

        JournalDao dao = new JournalDao(this);
        boolean ok = editing != null ? dao.update(entry) : dao.insert(entry) > 0;
        if (!ok) {
            Toast.makeText(this, R.string.toast_save_failed, Toast.LENGTH_SHORT).show();
            return;
        }
        saved = true;
        // The previous photograph was replaced or removed: delete the old file.
        if (originalPhoto != null && !originalPhoto.equals(entry.getImagePath())) {
            ImageUtils.delete(this, originalPhoto);
        }

        // "First Project Completed" is unlocked by a Completed entry.
        List<String> earned = (!wasCompleted && JournalEntry.STATUS_COMPLETED.equals(entry.getProgressStatus()))
                ? new RewardManager(this).checkAchievements() : null;
        if (!RewardNotice.show(this, earned, this::finish)) {
            Toast.makeText(this, editing != null ? R.string.toast_entry_updated : R.string.toast_entry_saved,
                    Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private Hobby findHobby(long id) {
        for (Hobby h : hobbies) if (h.getId() == id) return h;
        return null;
    }
}
