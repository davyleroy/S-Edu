package com.sedu;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    private static final int REQUEST_CAMERA = 1;
    private static final int REQUEST_EXPORT = 2;
    private static final String PREFERENCES = "s_edu_data";
    private static final String GRADES_KEY = "grades";
    private static final String CLASSES_KEY = "classes";
    private static final Pattern ID_PATTERN =
            Pattern.compile("(?<![A-Za-z0-9])([A-Za-z0-9][A-Za-z0-9_-]{1,19})(?![A-Za-z0-9])");

    private final ArrayList<GradeEntry> grades = new ArrayList<>();
    private final ArrayList<String> classes = new ArrayList<>();
    private SharedPreferences preferences;
    private String currentClass;
    private Uri cameraImageUri;
    private File cameraImageFile;
    private Spinner classSpinner;
    private EditText studentIdInput;
    private EditText studentNameInput;
    private EditText assignmentInput;
    private EditText scoreInput;
    private EditText maximumInput;
    private LinearLayout gradeList;
    private TextView gradeSummary;
    private ArrayAdapter<String> classAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        preferences = getSharedPreferences(PREFERENCES, MODE_PRIVATE);
        loadData();
        buildScreen();
    }

    private void loadData() {
        JSONArray savedClasses;
        try {
            savedClasses = new JSONArray(preferences.getString(CLASSES_KEY, "[]"));
            for (int i = 0; i < savedClasses.length(); i++) {
                String className = savedClasses.optString(i).trim();
                if (!className.isEmpty() && !classes.contains(className)) {
                    classes.add(className);
                }
            }
        } catch (JSONException ignored) {
            classes.clear();
        }
        if (classes.isEmpty()) {
            classes.add("Class 10 - A");
            classes.add("Class 10 - B");
        }
        currentClass = classes.get(0);

        try {
            JSONArray savedGrades = new JSONArray(preferences.getString(GRADES_KEY, "[]"));
            for (int i = 0; i < savedGrades.length(); i++) {
                JSONObject item = savedGrades.getJSONObject(i);
                grades.add(new GradeEntry(
                        item.optString("className"),
                        item.optString("studentId"),
                        item.optString("studentName"),
                        item.optString("assignment"),
                        item.optString("score"),
                        item.optString("maximum"),
                        item.optLong("recordedAt")));
            }
        } catch (JSONException ignored) {
            grades.clear();
        }
    }

    private void buildScreen() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(28), dp(20), dp(28));
        content.setBackgroundColor(Color.rgb(246, 248, 252));
        scrollView.addView(content);

        TextView title = text("S-Edu", 30, Color.rgb(27, 45, 80), true);
        content.addView(title);
        TextView subtitle = text("Student marks, made simple", 15, Color.DKGRAY, false);
        content.addView(subtitle, spaced(0, 3, 0, 22));

        TextView classLabel = text("CLASS", 12, Color.GRAY, true);
        content.addView(classLabel);
        LinearLayout classRow = new LinearLayout(this);
        classRow.setGravity(Gravity.CENTER_VERTICAL);
        classSpinner = new Spinner(this);
        classAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, classes);
        classAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        classSpinner.setAdapter(classAdapter);
        classSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(
                    android.widget.AdapterView<?> parent, View view, int position, long id) {
                currentClass = classes.get(position);
                renderGrades();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });
        classRow.addView(classSpinner, new LinearLayout.LayoutParams(0, dp(48), 1));
        Button addClass = button("+ Class");
        addClass.setOnClickListener(view -> addClass());
        classRow.addView(addClass, spaced(8, 0, 0, 0));
        content.addView(classRow, spaced(0, 0, 0, 18));

        addSectionTitle(content, "Student");
        studentIdInput = input("Student ID", InputType.TYPE_CLASS_TEXT);
        studentIdInput.setSingleLine(true);
        content.addView(studentIdInput, spaced(0, 8, 0, 8));
        studentNameInput = input("Student name (optional)", InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        studentNameInput.setSingleLine(true);
        content.addView(studentNameInput);
        LinearLayout studentActions = new LinearLayout(this);
        Button scanButton = button("Scan ID");
        scanButton.setOnClickListener(view -> scanStudentId());
        Button lookupButton = button("Find ID");
        lookupButton.setOnClickListener(view -> lookupStudent());
        studentActions.addView(scanButton, new LinearLayout.LayoutParams(0, dp(48), 1));
        studentActions.addView(lookupButton, new LinearLayout.LayoutParams(0, dp(48), 1));
        content.addView(studentActions, spaced(0, 10, 0, 20));

        addSectionTitle(content, "Record a mark");
        assignmentInput = input("Assignment or assessment", InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        assignmentInput.setSingleLine(true);
        content.addView(assignmentInput, spaced(0, 8, 0, 8));
        LinearLayout scoreRow = new LinearLayout(this);
        scoreInput = input("Score", InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        maximumInput = input("Out of", InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        scoreInput.setSingleLine(true);
        maximumInput.setSingleLine(true);
        scoreRow.addView(scoreInput, new LinearLayout.LayoutParams(0, dp(52), 1));
        scoreRow.addView(maximumInput, spacedWeight(10, 0, 0, 0));
        content.addView(scoreRow, spaced(0, 0, 0, 10));
        Button saveButton = button("Save mark");
        saveButton.setOnClickListener(view -> saveGrade());
        content.addView(saveButton);

        LinearLayout reportRow = new LinearLayout(this);
        reportRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView recentTitle = text("Recent marks", 19, Color.rgb(27, 45, 80), true);
        reportRow.addView(recentTitle, new LinearLayout.LayoutParams(0, dp(44), 1));
        Button exportButton = button("Export CSV");
        exportButton.setOnClickListener(view -> exportReport());
        reportRow.addView(exportButton);
        content.addView(reportRow, spaced(0, 20, 0, 0));
        gradeSummary = text("", 13, Color.GRAY, false);
        content.addView(gradeSummary, spaced(0, 0, 0, 8));
        gradeList = new LinearLayout(this);
        gradeList.setOrientation(LinearLayout.VERTICAL);
        content.addView(gradeList);

        setContentView(scrollView);
        renderGrades();
    }

    private void addSectionTitle(LinearLayout parent, String label) {
        parent.addView(text(label, 19, Color.rgb(27, 45, 80), true), spaced(0, 0, 0, 2));
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) {
            view.setTypeface(null, android.graphics.Typeface.BOLD);
        }
        return view;
    }

    private EditText input(String hint, int inputType) {
        EditText view = new EditText(this);
        view.setHint(hint);
        view.setInputType(inputType);
        view.setPadding(dp(12), dp(8), dp(12), dp(8));
        view.setBackgroundColor(Color.WHITE);
        view.setTextColor(Color.rgb(35, 44, 58));
        view.setHintTextColor(Color.GRAY);
        return view;
    }

    private Button button(String label) {
        Button view = new Button(this);
        view.setText(label);
        view.setAllCaps(false);
        view.setTextColor(Color.rgb(41, 79, 151));
        return view;
    }

    private LinearLayout.LayoutParams spaced(int left, int top, int right, int bottom) {
        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(dp(left), dp(top), dp(right), dp(bottom));
        return params;
    }

    private LinearLayout.LayoutParams spacedWeight(int left, int top, int right, int bottom) {
        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(0, dp(52), 1);
        params.setMargins(dp(left), dp(top), dp(right), dp(bottom));
        return params;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void addClass() {
        EditText classNameInput = input("Class name", InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Add a class")
                .setView(classNameInput)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Add", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String name = classNameInput.getText().toString().trim();
                    if (name.isEmpty()) {
                        toast("Enter a class name.");
                        return;
                    }
                    if (classes.contains(name)) {
                        toast("That class already exists.");
                        return;
                    }
                    classes.add(name);
                    classAdapter.notifyDataSetChanged();
                    classSpinner.setSelection(classes.size() - 1);
                    saveData();
                    dialog.dismiss();
                }));
        dialog.show();
    }

    private void lookupStudent() {
        String id = studentIdInput.getText().toString().trim();
        if (id.isEmpty()) {
            toast("Enter or scan a student ID first.");
            return;
        }
        for (GradeEntry entry : grades) {
            if (entry.className.equals(currentClass) && entry.studentId.equalsIgnoreCase(id)) {
                studentNameInput.setText(entry.studentName);
                toast("Student found in " + currentClass + ".");
                return;
            }
        }
        toast("No previous marks for this ID. You can record a new student.");
    }

    private void scanStudentId() {
        File scanDirectory = new File(getCacheDir(), "id-scans");
        if (!scanDirectory.exists() && !scanDirectory.mkdirs()) {
            toast("Could not prepare the camera.");
            return;
        }
        cameraImageFile = new File(scanDirectory, "student-id-scan.jpg");
        if (cameraImageFile.exists()) {
            cameraImageFile.delete();
        }
        cameraImageUri = FileProvider.getUriForFile(
                this, getPackageName() + ".fileprovider", cameraImageFile);
        Intent cameraIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        cameraIntent.putExtra(MediaStore.EXTRA_OUTPUT, cameraImageUri);
        cameraIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        try {
            startActivityForResult(cameraIntent, REQUEST_CAMERA);
        } catch (ActivityNotFoundException error) {
            deleteCapturedImage();
            toast("No camera app is available.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CAMERA) {
            if (resultCode == RESULT_OK && cameraImageUri != null) {
                recognizeId(cameraImageUri);
            } else if (cameraImageUri != null) {
                deleteCapturedImage();
            }
        } else if (requestCode == REQUEST_EXPORT && resultCode == RESULT_OK
                && data != null && data.getData() != null) {
            writeReport(data.getData());
        }
    }

    private void recognizeId(Uri imageUri) {
        try {
            InputImage image = InputImage.fromFilePath(this, imageUri);
            TextRecognizer recognizer =
                    TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            recognizer.process(image)
                    .addOnSuccessListener(result -> {
                        String recognizedText = result.getText().trim();
                        if (recognizedText.isEmpty()) {
                            toast("No text found. Enter the ID manually.");
                        } else {
                            confirmRecognizedId(recognizedText);
                        }
                        recognizer.close();
                        deleteCapturedImage();
                    })
                    .addOnFailureListener(error -> {
                        toast("Could not read the image. Enter the ID manually.");
                        recognizer.close();
                        deleteCapturedImage();
                    });
        } catch (IOException error) {
            toast("Could not open the captured image.");
            deleteCapturedImage();
        }
    }

    private void deleteCapturedImage() {
        if (cameraImageFile != null) {
            cameraImageFile.delete();
        }
        cameraImageFile = null;
        cameraImageUri = null;
    }

    private void confirmRecognizedId(String recognizedText) {
        Matcher matcher = ID_PATTERN.matcher(recognizedText);
        String suggestion = "";
        while (matcher.find()) {
            String candidate = matcher.group(1);
            if (candidate.matches(".*\\d.*")) {
                suggestion = candidate;
                break;
            }
        }
        if (suggestion.isEmpty()) {
            suggestion = recognizedText.split("\\R", 2)[0].trim();
        }
        EditText idInput = input("Verify student ID", InputType.TYPE_CLASS_TEXT);
        idInput.setSingleLine(true);
        idInput.setText(suggestion);
        new AlertDialog.Builder(this)
                .setTitle("Check scanned ID")
                .setMessage("OCR may be inaccurate. Confirm or edit the student ID.")
                .setView(idInput)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Use ID", (dialog, which) -> {
                    studentIdInput.setText(idInput.getText().toString().trim());
                    lookupStudent();
                })
                .show();
    }

    private void saveGrade() {
        String studentId = studentIdInput.getText().toString().trim();
        String studentName = studentNameInput.getText().toString().trim();
        String assignment = assignmentInput.getText().toString().trim();
        String score = scoreInput.getText().toString().trim();
        String maximum = maximumInput.getText().toString().trim();
        if (studentId.isEmpty() || assignment.isEmpty() || score.isEmpty() || maximum.isEmpty()) {
            toast("Enter a student ID, assessment, score, and maximum.");
            return;
        }
        if (!validScore(score, maximum)) {
            toast("Score must be between 0 and the maximum score.");
            return;
        }
        grades.add(new GradeEntry(
                currentClass, studentId, studentName, assignment, score, maximum,
                System.currentTimeMillis()));
        saveData();
        assignmentInput.setText("");
        scoreInput.setText("");
        maximumInput.setText("");
        renderGrades();
        toast("Mark saved.");
    }

    private void renderGrades() {
        if (gradeList == null || gradeSummary == null) {
            return;
        }
        gradeList.removeAllViews();
        int count = 0;
        for (GradeEntry entry : grades) {
            if (!entry.className.equals(currentClass)) {
                continue;
            }
            count++;
            String name = entry.studentName.isEmpty() ? entry.studentId
                    : entry.studentName + " · " + entry.studentId;
            TextView item = text(
                    name + "\n" + entry.assignment + "    " + entry.score + " / " + entry.maximum,
                    15, Color.rgb(35, 44, 58), false);
            item.setPadding(dp(14), dp(13), dp(14), dp(13));
            item.setBackgroundColor(Color.WHITE);
            item.setOnClickListener(view -> editGrade(entry));
            gradeList.addView(item, spaced(0, 0, 0, 8));
        }
        gradeSummary.setText(count + (count == 1 ? " mark" : " marks")
                + " · Tap a mark to edit");
    }

    private void editGrade(GradeEntry entry) {
        LinearLayout fields = new LinearLayout(this);
        fields.setOrientation(LinearLayout.VERTICAL);
        fields.setPadding(dp(20), 0, dp(20), 0);
        EditText editedScore = input("Score", InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText editedMaximum = input("Out of", InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        editedScore.setText(entry.score);
        editedMaximum.setText(entry.maximum);
        fields.addView(editedScore);
        fields.addView(editedMaximum, spaced(0, 8, 0, 0));
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(entry.studentId + " · " + entry.assignment)
                .setView(fields)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", null)
                .setNeutralButton("Delete", (ignored, which) -> {
                    grades.remove(entry);
                    saveData();
                    renderGrades();
                })
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String score = editedScore.getText().toString().trim();
                    String maximum = editedMaximum.getText().toString().trim();
                    if (!validScore(score, maximum)) {
                        toast("Enter a valid score no greater than the maximum.");
                        return;
                    }
                    int index = grades.indexOf(entry);
                    if (index >= 0) {
                        grades.set(index, new GradeEntry(
                                entry.className, entry.studentId, entry.studentName,
                                entry.assignment, score, maximum, System.currentTimeMillis()));
                        saveData();
                        renderGrades();
                    }
                    dialog.dismiss();
                }));
        dialog.show();
    }

    private boolean validScore(String score, String maximum) {
        try {
            double scoreValue = Double.parseDouble(score);
            double maximumValue = Double.parseDouble(maximum);
            return Double.isFinite(scoreValue) && Double.isFinite(maximumValue)
                    && maximumValue > 0 && scoreValue >= 0 && scoreValue <= maximumValue;
        } catch (NumberFormatException error) {
            return false;
        }
    }

    private void exportReport() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/csv");
        intent.putExtra(Intent.EXTRA_TITLE, fileName(currentClass) + "-report.csv");
        startActivityForResult(intent, REQUEST_EXPORT);
    }

    private String fileName(String value) {
        return value.trim().replaceAll("[^A-Za-z0-9._-]+", "-");
    }

    private void writeReport(Uri destination) {
        try (OutputStream output = getContentResolver().openOutputStream(destination)) {
            if (output == null) {
                throw new IOException("Unable to open destination");
            }
            output.write(GradeCsv.forClass(grades, currentClass).getBytes(StandardCharsets.UTF_8));
            toast("Report saved. Choose Google Drive in the file picker to store it there.");
        } catch (IOException error) {
            toast("Could not save the report.");
        }
    }

    private void saveData() {
        JSONArray savedClasses = new JSONArray();
        for (String className : classes) {
            savedClasses.put(className);
        }
        JSONArray savedGrades = new JSONArray();
        for (GradeEntry entry : grades) {
            JSONObject item = new JSONObject();
            try {
                item.put("className", entry.className);
                item.put("studentId", entry.studentId);
                item.put("studentName", entry.studentName);
                item.put("assignment", entry.assignment);
                item.put("score", entry.score);
                item.put("maximum", entry.maximum);
                item.put("recordedAt", entry.recordedAt);
                savedGrades.put(item);
            } catch (JSONException ignored) {
                toast("Could not save a mark.");
            }
        }
        preferences.edit()
                .putString(CLASSES_KEY, savedClasses.toString())
                .putString(GRADES_KEY, savedGrades.toString())
                .apply();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
