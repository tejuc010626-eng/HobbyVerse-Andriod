package com.example.hobbyverse.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.hobbyverse.R;
import com.example.hobbyverse.database.HobbyDao;
import com.example.hobbyverse.database.SessionDao;
import com.example.hobbyverse.models.ActivitySession;
import com.example.hobbyverse.models.Hobby;
import com.example.hobbyverse.utils.DatePickerHelper;
import com.example.hobbyverse.utils.DateUtils;
import com.example.hobbyverse.utils.RewardManager;
import com.example.hobbyverse.utils.TimerStore;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Calendar;
import java.util.List;

/**
 * Session timer and manual time entry.
 * State lives in {@link TimerStore} (timestamps), so the timer survives leaving the screen,
 * process death and reopening. Only one session can be in progress at a time.
 */
public class TimerActivity extends AppCompatActivity {

    public static final String EXTRA_HOBBY_ID = "hobby_id";

    private static final String KEY_SELECTED = "selected_hobby";
    private static final String KEY_MANUAL_DATE = "manual_date";
    private static final long MIN_SESSION_MS = 60_000L;
    private static final int MAX_MANUAL_MINUTES = 12 * 60;

    private TimerStore timer;
    private List<Hobby> hobbies;
    private Hobby selected;
    private boolean manualMode;
    private String manualDate;

    private TextView tvElapsed, tvStatus, tvTimerHobby;
    private CircularProgressIndicator progressSeconds;
    private View btnStart, btnPause, btnResume, btnStop, btnDiscard, btnSave, panelTimer, panelManual, btnModeManual;
    private TextInputLayout tilHobby, tilManualDate, tilHours, tilMinutes;
    private TextInputEditText etNotes, etManualDate, etHours, etMinutes;
    private MaterialAutoCompleteTextView actHobby;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            renderClock();
            handler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_timer);

        hobbies = new HobbyDao(this).getAll();
        if (hobbies.isEmpty()) {
            Toast.makeText(this, R.string.timer_need_hobby, Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, AddEditHobbyActivity.class));
            finish();
            return;
        }
        timer = new TimerStore(this);
        bindViews();

        // Which hobby? An active session always wins; otherwise the requested or remembered one.
        long requested = getIntent().getLongExtra(EXTRA_HOBBY_ID, -1);
        if (timer.isActive()) {
            selected = findHobby(timer.getHobbyId());
            if (selected == null) {
                timer.clear();   // its hobby was deleted
            } else if (requested > 0 && requested != selected.getId()) {
                Toast.makeText(this, getString(R.string.timer_other_active, selected.getName()),
                        Toast.LENGTH_LONG).show();
            }
        }
        if (selected == null) {
            long remembered = savedInstanceState != null ? savedInstanceState.getLong(KEY_SELECTED, -1) : -1;
            selected = findHobby(remembered > 0 ? remembered : requested);
            if (selected == null) selected = hobbies.get(0);
        }
        manualDate = savedInstanceState != null ? savedInstanceState.getString(KEY_MANUAL_DATE) : null;
        if (manualDate == null) manualDate = DateUtils.today();

        String[] names = new String[hobbies.size()];
        for (int i = 0; i < names.length; i++) names[i] = hobbies.get(i).getName();
        actHobby.setSimpleItems(names);
        actHobby.setText(selected.getName(), false);
        actHobby.setOnItemClickListener((parent, view, position, id) -> {
            selected = hobbies.get(position);
            render();
        });

        if (timer.isActive()) etNotes.setText(timer.getNotes());
        etNotes.addTextChangedListener(new SimpleWatcher(() -> {
            if (timer.isActive()) timer.setNotes(textOf(etNotes));
        }));
        etHours.addTextChangedListener(new SimpleWatcher(() -> tilHours.setError(null)));
        etMinutes.addTextChangedListener(new SimpleWatcher(() -> tilHours.setError(null)));
        etManualDate.setText(DateUtils.formatDisplay(manualDate));

        MaterialButtonToggleGroup toggle = findViewById(R.id.toggleMode);
        toggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            manualMode = checkedId == R.id.btnModeManual;
            render();
        });

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnStart.setOnClickListener(v -> {
            timer.start(selected.getId(), System.currentTimeMillis());
            timer.setNotes(textOf(etNotes));
            render();
        });
        btnPause.setOnClickListener(v -> {
            timer.pause(System.currentTimeMillis());
            render();
        });
        btnResume.setOnClickListener(v -> {
            timer.resume(System.currentTimeMillis());
            render();
        });
        btnStop.setOnClickListener(v -> {
            timer.stop(System.currentTimeMillis());
            render();
        });
        btnDiscard.setOnClickListener(v -> confirmDiscard());
        btnSave.setOnClickListener(v -> {
            if (manualMode) saveManual();
            else saveTimed();
        });
        View.OnClickListener pickDate = v -> DatePickerHelper.showPastDatePicker(this,
                R.string.hint_session_date, manualDate, date -> {
                    manualDate = date;
                    etManualDate.setText(DateUtils.formatDisplay(date));
                });
        etManualDate.setOnClickListener(pickDate);
        tilManualDate.setEndIconOnClickListener(pickDate);
    }

    private void bindViews() {
        tvElapsed = findViewById(R.id.tvElapsed);
        tvStatus = findViewById(R.id.tvTimerStatus);
        tvTimerHobby = findViewById(R.id.tvTimerHobby);
        progressSeconds = findViewById(R.id.progressSeconds);
        btnStart = findViewById(R.id.btnStart);
        btnPause = findViewById(R.id.btnPause);
        btnResume = findViewById(R.id.btnResume);
        btnStop = findViewById(R.id.btnStop);
        btnDiscard = findViewById(R.id.btnDiscard);
        btnSave = findViewById(R.id.btnSaveSession);
        btnModeManual = findViewById(R.id.btnModeManual);
        panelTimer = findViewById(R.id.panelTimer);
        panelManual = findViewById(R.id.panelManual);
        tilHobby = findViewById(R.id.tilHobby);
        tilManualDate = findViewById(R.id.tilManualDate);
        tilHours = findViewById(R.id.tilHours);
        tilMinutes = findViewById(R.id.tilMinutes);
        etNotes = findViewById(R.id.etNotes);
        etManualDate = findViewById(R.id.etManualDate);
        etHours = findViewById(R.id.etHours);
        etMinutes = findViewById(R.id.etMinutes);
        actHobby = findViewById(R.id.actHobby);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (timer == null) return;
        render();
        handler.post(ticker);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (selected != null) outState.putLong(KEY_SELECTED, selected.getId());
        outState.putString(KEY_MANUAL_DATE, manualDate);
    }

    // ------------------------------------------------------------------ rendering

    private void render() {
        TimerStore.State state = timer.getState();
        boolean idle = state == TimerStore.State.IDLE;

        // Hobby and mode can only change while no session is in progress.
        tilHobby.setEnabled(idle);
        btnModeManual.setEnabled(idle);
        if (!idle && manualMode) {
            ((MaterialButtonToggleGroup) findViewById(R.id.toggleMode)).check(R.id.btnModeTimer);
            return; // the toggle listener re-renders
        }

        panelTimer.setVisibility(manualMode ? View.GONE : View.VISIBLE);
        panelManual.setVisibility(manualMode ? View.VISIBLE : View.GONE);

        btnStart.setVisibility(state == TimerStore.State.IDLE ? View.VISIBLE : View.GONE);
        btnPause.setVisibility(state == TimerStore.State.RUNNING ? View.VISIBLE : View.GONE);
        btnResume.setVisibility(state == TimerStore.State.PAUSED || state == TimerStore.State.STOPPED
                ? View.VISIBLE : View.GONE);
        btnStop.setVisibility(state == TimerStore.State.RUNNING || state == TimerStore.State.PAUSED
                ? View.VISIBLE : View.GONE);
        if (state == TimerStore.State.STOPPED) {
            // A stopped session can still be resumed if it was stopped by mistake.
            btnResume.setOnClickListener(v -> {
                timer.resumeAfterStop(System.currentTimeMillis());
                render();
            });
        } else {
            btnResume.setOnClickListener(v -> {
                timer.resume(System.currentTimeMillis());
                render();
            });
        }

        btnDiscard.setVisibility(!manualMode && !idle ? View.VISIBLE : View.GONE);
        btnSave.setEnabled(manualMode || state == TimerStore.State.STOPPED);

        switch (state) {
            case RUNNING:
                tvStatus.setText(R.string.status_running);
                break;
            case PAUSED:
                tvStatus.setText(R.string.status_paused);
                break;
            case STOPPED:
                tvStatus.setText(R.string.status_stopped);
                break;
            default:
                tvStatus.setText(R.string.status_ready);
        }
        tvTimerHobby.setText(selected.getName());
        renderClock();
    }

    private void renderClock() {
        long elapsed = timer.getElapsedMs(System.currentTimeMillis());
        tvElapsed.setText(DateUtils.formatClock(elapsed));
        progressSeconds.setProgressCompat((int) ((elapsed / 1000) % 60), false);
    }

    // ------------------------------------------------------------------ actions

    private void confirmDiscard() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.discard_title)
                .setMessage(R.string.discard_msg)
                .setNegativeButton(R.string.action_keep, null)
                .setPositiveButton(R.string.action_discard, (d, w) -> {
                    timer.clear();
                    etNotes.setText("");
                    render();
                })
                .show();
    }

    private void saveTimed() {
        if (timer.getState() != TimerStore.State.STOPPED) return;
        long elapsed = timer.getElapsedMs(System.currentTimeMillis());
        if (elapsed < MIN_SESSION_MS) {
            Toast.makeText(this, R.string.err_session_short, Toast.LENGTH_LONG).show();
            return;
        }
        long start = timer.getFirstStart();
        long end = Math.max(start, timer.getStoppedAt());
        ActivitySession s = new ActivitySession();
        s.setHobbyId(selected.getId());
        s.setStartTime(start);
        s.setEndTime(end);
        s.setDurationSeconds(elapsed / 1000);
        s.setNotes(emptyToNull(textOf(etNotes)));
        s.setSessionDate(DateUtils.toDbDate(start));
        if (persist(s)) timer.clear();
    }

    private void saveManual() {
        int hours = parseIntOrZero(textOf(etHours));
        int minutes = parseIntOrZero(textOf(etMinutes));
        int total = hours * 60 + minutes;
        if (minutes > 59 || total < 1 || total > MAX_MANUAL_MINUTES) {
            tilHours.setError(getString(R.string.err_manual_duration));
            return;
        }
        if (!DateUtils.isValid(manualDate) || DateUtils.daysBetween(DateUtils.today(), manualDate) > 0) {
            tilManualDate.setError(getString(R.string.err_session_date));
            return;
        }
        tilManualDate.setError(null);

        // End at "now" for today's entries, otherwise at 9 pm on the chosen day.
        long end;
        if (manualDate.equals(DateUtils.today())) {
            end = System.currentTimeMillis();
        } else {
            Calendar c = DateUtils.parse(manualDate);
            c.set(Calendar.HOUR_OF_DAY, 21);
            end = c.getTimeInMillis();
        }
        long durationMs = total * 60_000L;
        ActivitySession s = new ActivitySession();
        s.setHobbyId(selected.getId());
        s.setStartTime(end - durationMs);
        s.setEndTime(end);
        s.setDurationSeconds(total * 60L);
        s.setNotes(emptyToNull(textOf(etNotes)));
        s.setSessionDate(manualDate);
        persist(s);
    }

    /** Inserts the session, applies rewards and shows what was earned. */
    private boolean persist(ActivitySession s) {
        long id = new SessionDao(this).insert(s);
        if (id <= 0) {
            Toast.makeText(this, R.string.toast_save_failed, Toast.LENGTH_SHORT).show();
            return false;
        }
        List<String> earned = new RewardManager(this).onSessionSaved(id, s.getHobbyId(), s.getSessionDate());
        StringBuilder msg = new StringBuilder(getString(R.string.session_saved_msg,
                DateUtils.formatDuration(s.getDurationSeconds()), selected.getName()));
        if (!earned.isEmpty()) {
            msg.append("\n");
            for (String line : earned) msg.append("\n").append(line);
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.session_saved_title)
                .setMessage(msg.toString())
                .setCancelable(false)
                .setPositiveButton(R.string.action_done, (d, w) -> finish())
                .show();
        return true;
    }

    // ------------------------------------------------------------------ helpers

    private Hobby findHobby(long id) {
        for (Hobby h : hobbies) if (h.getId() == id) return h;
        return null;
    }

    private static String textOf(TextInputEditText et) {
        Editable e = et.getText();
        return e == null ? "" : e.toString().trim();
    }

    private static String emptyToNull(String s) {
        return TextUtils.isEmpty(s) ? null : s;
    }

    private static int parseIntOrZero(String s) {
        try {
            return s.isEmpty() ? 0 : Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** TextWatcher that runs an action after every change. */
    private static final class SimpleWatcher implements TextWatcher {
        private final Runnable action;

        SimpleWatcher(Runnable action) {
            this.action = action;
        }

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
        }

        @Override
        public void afterTextChanged(Editable s) {
            action.run();
        }
    }
}
