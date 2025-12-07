/*
 * Copyright (C) 2007 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.example.android.notepad;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.database.Cursor;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Bundle;
import android.util.AttributeSet;
import android.util.Log;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

/**
 * 此活动负责处理笔记的编辑工作。
 */
public class NoteEditor extends Activity {
    private static final String TAG = "NoteEditor";

    private static final String[] PROJECTION =
            new String[] {
                    NotePad.Notes._ID,
                    NotePad.Notes.COLUMN_NAME_TITLE,
                    NotePad.Notes.COLUMN_NAME_NOTE,
                    NotePad.Notes.COLUMN_NAME_CATEGORY_ID,
                    // 新增待办相关列
                    NotePad.Notes.COLUMN_NAME_IS_TODO,
                    NotePad.Notes.COLUMN_NAME_TODO_STATUS,
                    NotePad.Notes.COLUMN_NAME_TODO_PRIORITY,
                    NotePad.Notes.COLUMN_NAME_TODO_DUE_DATE
            };

    private static final String ORIGINAL_CONTENT = "origContent";
    private static final int STATE_EDIT = 0;
    private static final int STATE_INSERT = 1;

    private int mState;
    private Uri mUri;
    private Cursor mCursor;
    private EditText mText;
    private String mOriginalContent;

    // 分类相关变量
    private Spinner mCategorySpinner;
    private long mCurrentCategoryId = 1;
    private HashMap<String, Long> mCategoryMap = new HashMap<>();

    // 待办相关变量
    private CheckBox mIsTodoCheckBox;
    private RadioGroup mTodoStatusRadioGroup;
    private RadioButton mTodoStatusNotStarted;
    private RadioButton mTodoStatusCompleted;
    private Spinner mTodoPrioritySpinner;
    private Button mTodoDueDateButton;
    private TextView mTodoDueDateText;
    private long mTodoDueDate = 0;

    /**
     * 自定义的EditText，显示行线
     */
    public static class LinedEditText extends EditText {
        private Rect mRect;
        private Paint mPaint;

        public LinedEditText(Context context, AttributeSet attrs) {
            super(context, attrs);
            mRect = new Rect();
            mPaint = new Paint();
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setColor(0x800000FF);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int count = getLineCount();
            Rect r = mRect;
            Paint paint = mPaint;

            for (int i = 0; i < count; i++) {
                int baseline = getLineBounds(i, r);
                canvas.drawLine(r.left, baseline + 1, r.right, baseline + 1, paint);
            }
            super.onDraw(canvas);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final Intent intent = getIntent();
        final String action = intent.getAction();

        if (Intent.ACTION_EDIT.equals(action)) {
            mState = STATE_EDIT;
            mUri = intent.getData();
        } else if (Intent.ACTION_INSERT.equals(action)
                || Intent.ACTION_PASTE.equals(action)) {
            mState = STATE_INSERT;
            mUri = getContentResolver().insert(intent.getData(), null);

            if (mUri == null) {
                Log.e(TAG, "Failed to insert new note into " + getIntent().getData());
                finish();
                return;
            }
            setResult(RESULT_OK, (new Intent()).setAction(mUri.toString()));
        } else {
            Log.e(TAG, "Unknown action, exiting");
            finish();
            return;
        }

        mCursor = managedQuery(mUri, PROJECTION, null, null, null);

        setContentView(R.layout.note_editor);

        // 初始化分类下拉列表
        mCategorySpinner = (Spinner) findViewById(R.id.category_spinner);
        loadCategoriesIntoSpinner();
        mCategorySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedCategoryName = (String) parent.getItemAtPosition(position);
                if (mCategoryMap.containsKey(selectedCategoryName)) {
                    mCurrentCategoryId = mCategoryMap.get(selectedCategoryName);
                } else {
                    mCurrentCategoryId = 1;
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        // 初始化待办相关控件
        initTodoControls();

        mText = (EditText) findViewById(R.id.note);

        if (savedInstanceState != null) {
            mOriginalContent = savedInstanceState.getString(ORIGINAL_CONTENT);
        }

        if (Intent.ACTION_PASTE.equals(action)) {
            performPaste();
            mState = STATE_EDIT;
        }
    }

    /**
     * 初始化待办相关控件
     */
    private void initTodoControls() {
        mIsTodoCheckBox = (CheckBox) findViewById(R.id.is_todo_checkbox);
        mTodoStatusRadioGroup = (RadioGroup) findViewById(R.id.todo_status_group);
        mTodoStatusNotStarted = (RadioButton) findViewById(R.id.todo_status_not_started);
        mTodoStatusCompleted = (RadioButton) findViewById(R.id.todo_status_completed);
        mTodoPrioritySpinner = (Spinner) findViewById(R.id.todo_priority_spinner);
        mTodoDueDateButton = (Button) findViewById(R.id.todo_due_date_button);
        mTodoDueDateText = (TextView) findViewById(R.id.todo_due_date_text);

        // 设置待办切换监听器
        mIsTodoCheckBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                updateTodoSectionVisibility(isChecked);
            }
        });

        // 设置优先级下拉列表
        ArrayAdapter<CharSequence> priorityAdapter = ArrayAdapter.createFromResource(this,
                R.array.todo_priority_array, android.R.layout.simple_spinner_item);
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        mTodoPrioritySpinner.setAdapter(priorityAdapter);
        mTodoPrioritySpinner.setSelection(NotePad.TODO_PRIORITY_MEDIUM);

        // 设置截止日期按钮点击事件
        mTodoDueDateButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDatePicker();
            }
        });

        // 初始化时，确保待办设置区域隐藏（新建笔记时）
        if (mState == STATE_INSERT) {
            mIsTodoCheckBox.setChecked(false);
            updateTodoSectionVisibility(false);
        }
    }

    /**
     * 更新待办设置区域的可见性
     */
    private void updateTodoSectionVisibility(boolean show) {
        int visibility = show ? View.VISIBLE : View.GONE;
        findViewById(R.id.todo_status_layout).setVisibility(visibility);
        findViewById(R.id.todo_priority_layout).setVisibility(visibility);
        findViewById(R.id.todo_due_date_layout).setVisibility(visibility);

        if (show) {
            mTodoStatusNotStarted.setChecked(true);
        }
    }

    /**
     * 显示日期选择器
     */
    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        if (mTodoDueDate > 0) {
            calendar.setTimeInMillis(mTodoDueDate);
        }

        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                        Calendar cal = Calendar.getInstance();
                        cal.set(year, month, dayOfMonth);
                        mTodoDueDate = cal.getTimeInMillis();
                        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                        mTodoDueDateText.setText(sdf.format(cal.getTime()));
                    }
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH));

        datePickerDialog.show();
    }

    /**
     * 加载分类到下拉列表
     */
    private void loadCategoriesIntoSpinner() {
        Cursor categoryCursor = null;
        List<String> categoryNames = new ArrayList<>();
        mCategoryMap.clear();

        try {
            categoryCursor = getContentResolver().query(
                    NotePad.Categories.CONTENT_URI,
                    new String[]{NotePad.Categories._ID, NotePad.Categories.COLUMN_NAME_CATEGORY_NAME},
                    null,
                    null,
                    NotePad.Categories.COLUMN_NAME_CATEGORY_NAME + " ASC"
            );

            if (categoryCursor != null && categoryCursor.moveToFirst()) {
                do {
                    long catId = categoryCursor.getLong(categoryCursor.getColumnIndex(NotePad.Categories._ID));
                    String catName = categoryCursor.getString(categoryCursor.getColumnIndex(NotePad.Categories.COLUMN_NAME_CATEGORY_NAME));
                    categoryNames.add(catName);
                    mCategoryMap.put(catName, catId);
                } while (categoryCursor.moveToNext());
            } else {
                categoryNames.add("默认");
                mCategoryMap.put("默认", 1L);
            }
        } catch (Exception e) {
            Log.e(TAG, "加载分类时出错", e);
            categoryNames.add("默认");
            mCategoryMap.put("默认", 1L);
        } finally {
            if (categoryCursor != null) {
                categoryCursor.close();
            }
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                categoryNames
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        mCategorySpinner.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();

        // 注意：这里将待办区域默认显示，因为我们已经将todo_section的visibility改为visible
        // 我们需要根据是否是新建来决定是否隐藏待办区域

        if (mCursor != null) {
            mCursor.requery();

            // 只有在编辑现有笔记时才需要moveToFirst
            if (mState == STATE_EDIT) {
                mCursor.moveToFirst();
            }

            // 设置分类下拉列表
            int colCategoryIdIndex = mCursor.getColumnIndex(NotePad.Notes.COLUMN_NAME_CATEGORY_ID);
            if (colCategoryIdIndex != -1 && mState == STATE_EDIT) {
                long noteCategoryId = mCursor.getLong(colCategoryIdIndex);
                mCurrentCategoryId = noteCategoryId;

                String categoryNameToSelect = null;
                for (String name : mCategoryMap.keySet()) {
                    if (mCategoryMap.get(name) == noteCategoryId) {
                        categoryNameToSelect = name;
                        break;
                    }
                }
                if (categoryNameToSelect != null) {
                    ArrayAdapter<String> adapter = (ArrayAdapter<String>) mCategorySpinner.getAdapter();
                    int position = adapter.getPosition(categoryNameToSelect);
                    if (position >= 0) {
                        mCategorySpinner.setSelection(position);
                    }
                }
            }

            // 设置待办相关控件
            if (mState == STATE_EDIT) {
                int colIsTodoIndex = mCursor.getColumnIndex(NotePad.Notes.COLUMN_NAME_IS_TODO);
                int colTodoStatusIndex = mCursor.getColumnIndex(NotePad.Notes.COLUMN_NAME_TODO_STATUS);
                int colTodoPriorityIndex = mCursor.getColumnIndex(NotePad.Notes.COLUMN_NAME_TODO_PRIORITY);
                int colTodoDueDateIndex = mCursor.getColumnIndex(NotePad.Notes.COLUMN_NAME_TODO_DUE_DATE);

                if (colIsTodoIndex != -1) {
                    int isTodo = mCursor.getInt(colIsTodoIndex);
                    mIsTodoCheckBox.setChecked(isTodo == 1);
                    updateTodoSectionVisibility(isTodo == 1);

                    if (isTodo == 1) {
                        // 设置待办状态
                        int todoStatus = mCursor.getInt(colTodoStatusIndex);
                        if (todoStatus == NotePad.TODO_STATUS_COMPLETED) {
                            mTodoStatusCompleted.setChecked(true);
                        } else {
                            mTodoStatusNotStarted.setChecked(true);
                        }

                        // 设置优先级
                        int priority = mCursor.getInt(colTodoPriorityIndex);
                        mTodoPrioritySpinner.setSelection(priority);

                        // 设置截止日期
                        mTodoDueDate = mCursor.getLong(colTodoDueDateIndex);
                        if (mTodoDueDate > 0) {
                            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                            mTodoDueDateText.setText(sdf.format(new Date(mTodoDueDate)));
                        } else {
                            mTodoDueDateText.setText("");
                        }
                    }
                }
            } else if (mState == STATE_INSERT) {
                // 新建笔记时，默认不勾选待办事项，隐藏待办设置区域
                mIsTodoCheckBox.setChecked(false);
                updateTodoSectionVisibility(false);
            }

            if (mState == STATE_EDIT) {
                int colTitleIndex = mCursor.getColumnIndex(NotePad.Notes.COLUMN_NAME_TITLE);
                String title = mCursor.getString(colTitleIndex);
                Resources res = getResources();
                String text = String.format(res.getString(R.string.title_edit), title);
                setTitle(text);

                // 获取笔记内容
                int colNoteIndex = mCursor.getColumnIndex(NotePad.Notes.COLUMN_NAME_NOTE);
                String note = mCursor.getString(colNoteIndex);
                mText.setTextKeepState(note);

                if (mOriginalContent == null) {
                    mOriginalContent = note;
                }
            } else if (mState == STATE_INSERT) {
                setTitle(getText(R.string.title_create));
                // 新建笔记时，清空编辑框
                mText.setText("");
                mOriginalContent = "";
            }
        } else {
            setTitle(getText(R.string.error_title));
            mText.setText(getText(R.string.error_message));
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putString(ORIGINAL_CONTENT, mOriginalContent);
    }

    @Override
    protected void onPause() {
        super.onPause();

        if (mCursor != null) {
            String text = mText.getText().toString();
            int length = text.length();

            if (isFinishing() && (length == 0)) {
                setResult(RESULT_CANCELED);
                deleteNote();
            } else if (mState == STATE_EDIT) {
                updateNote(text, null);
            } else if (mState == STATE_INSERT) {
                updateNote(text, text);
                mState = STATE_EDIT;
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.editor_options_menu, menu);

        if (mState == STATE_EDIT) {
            Intent intent = new Intent(null, mUri);
            intent.addCategory(Intent.CATEGORY_ALTERNATIVE);
            menu.addIntentOptions(Menu.CATEGORY_ALTERNATIVE, 0, 0,
                    new ComponentName(this, NoteEditor.class), null, intent, 0, null);
        }

        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        if (mCursor != null && mState == STATE_EDIT) {
            int colNoteIndex = mCursor.getColumnIndex(NotePad.Notes.COLUMN_NAME_NOTE);
            String savedNote = mCursor.getString(colNoteIndex);
            String currentNote = mText.getText().toString();
            if (savedNote.equals(currentNote)) {
                menu.findItem(R.id.menu_revert).setVisible(false);
            } else {
                menu.findItem(R.id.menu_revert).setVisible(true);
            }
        }
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if(id== R.id.menu_save) {
            String text = mText.getText().toString();
            updateNote(text, null);
            finish();
        } else if (id == R.id.menu_delete) {
            deleteNote();
            finish();
        } else if (id == R.id.menu_revert) {
            cancelNote();
        }
        return super.onOptionsItemSelected(item);
    }

    private final void performPaste() {
        ClipboardManager clipboard = (ClipboardManager)
                getSystemService(Context.CLIPBOARD_SERVICE);
        ContentResolver cr = getContentResolver();
        ClipData clip = clipboard.getPrimaryClip();

        if (clip != null) {
            String text=null;
            String title=null;
            long categoryId = mCurrentCategoryId;

            ClipData.Item item = clip.getItemAt(0);
            Uri uri = item.getUri();

            if (uri != null && NotePad.Notes.CONTENT_ITEM_TYPE.equals(cr.getType(uri))) {
                Cursor orig = cr.query(
                        uri,
                        PROJECTION,
                        null,
                        null,
                        null
                );

                if (orig != null) {
                    if (orig.moveToFirst()) {
                        int colNoteIndex = mCursor.getColumnIndex(NotePad.Notes.COLUMN_NAME_NOTE);
                        int colTitleIndex = mCursor.getColumnIndex(NotePad.Notes.COLUMN_NAME_TITLE);
                        int colCategoryIdIndex = mCursor.getColumnIndex(NotePad.Notes.COLUMN_NAME_CATEGORY_ID);
                        text = orig.getString(colNoteIndex);
                        title = orig.getString(colTitleIndex);
                        if (colCategoryIdIndex != -1) {
                            categoryId = orig.getLong(colCategoryIdIndex);
                        }
                    }
                    orig.close();
                }
            }

            if (text == null) {
                text = item.coerceToText(this).toString();
            }

            updateNoteWithCategory(text, title, categoryId);
        }
    }

    private final void updateNote(String text, String title) {
        updateNoteWithCategory(text, title, mCurrentCategoryId);
    }

    private final void updateNoteWithCategory(String text, String title, long categoryId) {
        ContentValues values = new ContentValues();
        values.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, System.currentTimeMillis());
        values.put(NotePad.Notes.COLUMN_NAME_CATEGORY_ID, categoryId);

        // 保存待办相关属性
        boolean isTodo = mIsTodoCheckBox.isChecked();
        values.put(NotePad.Notes.COLUMN_NAME_IS_TODO, isTodo ? 1 : 0);

        if (isTodo) {
            int todoStatus = mTodoStatusRadioGroup.getCheckedRadioButtonId() == R.id.todo_status_completed ?
                    NotePad.TODO_STATUS_COMPLETED : NotePad.TODO_STATUS_NOT_STARTED;
            values.put(NotePad.Notes.COLUMN_NAME_TODO_STATUS, todoStatus);

            int priority = mTodoPrioritySpinner.getSelectedItemPosition();
            values.put(NotePad.Notes.COLUMN_NAME_TODO_PRIORITY, priority);

            values.put(NotePad.Notes.COLUMN_NAME_TODO_DUE_DATE, mTodoDueDate);
        } else {
            // 如果不是待办事项，清除待办相关字段
            values.put(NotePad.Notes.COLUMN_NAME_TODO_STATUS, NotePad.TODO_STATUS_NOT_STARTED);
            values.put(NotePad.Notes.COLUMN_NAME_TODO_PRIORITY, NotePad.TODO_PRIORITY_MEDIUM);
            values.put(NotePad.Notes.COLUMN_NAME_TODO_DUE_DATE, 0);
        }

        if (mState == STATE_INSERT) {
            if (title == null) {
                int length = text.length();
                title = text.substring(0, Math.min(30, length));
                if (length > 30) {
                    int lastSpace = title.lastIndexOf(' ');
                    if (lastSpace > 0) {
                        title = title.substring(0, lastSpace);
                    }
                }
            }
            values.put(NotePad.Notes.COLUMN_NAME_TITLE, title);
        } else if (title != null) {
            values.put(NotePad.Notes.COLUMN_NAME_TITLE, title);
        }

        values.put(NotePad.Notes.COLUMN_NAME_NOTE, text);

        getContentResolver().update(mUri, values, null, null);
    }

    private final void cancelNote() {
        if (mCursor != null) {
            if (mState == STATE_EDIT) {
                mCursor.close();
                mCursor = null;
                ContentValues values = new ContentValues();
                values.put(NotePad.Notes.COLUMN_NAME_NOTE, mOriginalContent);
                getContentResolver().update(mUri, values, null, null);
            } else if (mState == STATE_INSERT) {
                deleteNote();
            }
        }
        setResult(RESULT_CANCELED);
        finish();
    }

    private final void deleteNote() {
        if (mCursor != null) {
            mCursor.close();
            mCursor = null;
            getContentResolver().delete(mUri, null, null);
            mText.setText("");
        }
    }
}