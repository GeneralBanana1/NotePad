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

import android.app.ListActivity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.ContextMenu;
import android.view.ContextMenu.ContextMenuInfo;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ListView;
import android.widget.SearchView;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;


/**
 * 显示笔记列表的主界面Activity。如果启动Intent中包含数据URI，则显示该URI指定的笔记列表；
 * 否则默认显示 {@link NotePadProvider} 提供的全部笔记内容。
 *
 * 注意：此Activity中的Provider操作在UI线程上执行，这不是一个好的实践。
 * 这里这样做只是为了代码更易读。实际应用应使用 {@link android.content.AsyncQueryHandler} 或
 * {@link android.os.AsyncTask} 在单独线程上异步执行操作。
 */
public class NotesList extends ListActivity {

    // 用于记录和调试的日志标签
    private static final String TAG = "NotesList";

    /**
     * 游标适配器所需的列定义
     */
    private static final String[] PROJECTION = new String[] {
            NotePad.Notes._ID, // 0 - 笔记ID
            NotePad.Notes.COLUMN_NAME_TITLE, // 1 - 笔记标题
            NotePad.Notes.COLUMN_NAME_CREATE_DATE, // 2 - 创建日期
            // 新增待办相关列
            NotePad.Notes.COLUMN_NAME_IS_TODO,
            NotePad.Notes.COLUMN_NAME_TODO_STATUS,
            NotePad.Notes.COLUMN_NAME_TODO_PRIORITY,
            NotePad.Notes.COLUMN_NAME_TODO_DUE_DATE,
            NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE
    };

    /** 标题列的索引 */
    private static final int COLUMN_INDEX_TITLE = 1;
    /** 创建日期列的索引 */
    private static final int COLUMN_INDEX_CREATE_DATE = 2;
    /** 是否为待办事项列的索引 */
    private static final int COLUMN_INDEX_IS_TODO = 3;
    /** 待办状态列的索引 */
    private static final int COLUMN_INDEX_TODO_STATUS = 4;
    /** 待办优先级列的索引 */
    private static final int COLUMN_INDEX_TODO_PRIORITY = 5;
    /** 待办截止日期列的索引 */
    private static final int COLUMN_INDEX_TODO_DUE_DATE = 6;

    // 搜索查询的关键词
    private String mSearchQuery;
    // 搜索框视图
    private SearchView mSearchView;

    // 分类筛选相关变量
    private long mCurrentFilterCategoryId = -1; // 当前筛选的分类ID，-1表示无筛选
    private String mCurrentFilterCategoryName = ""; // 当前筛选的分类名称

    // 待办筛选相关变量
    private boolean mShowOnlyTodos = false; // 是否只显示待办事项

    /**
     * 当Android从头开始启动此Activity时调用onCreate方法。
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 隐藏标题栏中的应用名称
        if (getActionBar() != null) {
            getActionBar().setDisplayShowTitleEnabled(false);
        }

        // 用户无需按住键即可使用菜单快捷键
        setDefaultKeyMode(DEFAULT_KEYS_SHORTCUT);

        /* 如果启动此Activity的Intent中没有数据，则此Activity是通过匹配MAIN操作的意图过滤器启动的。
         * 此时应使用默认的Provider URI。
         */
        // 获取启动此Activity的Intent
        Intent intent = getIntent();

        // 如果Intent中没有关联数据，则将数据设置为默认URI，该URI访问笔记列表
        if (intent.getData() == null) {
            intent.setData(NotePad.Notes.CONTENT_URI);
        }

        /*
         * 为ListView设置上下文菜单激活的回调。监听器设置为当前Activity。
         * 效果是为ListView中的项目启用上下文菜单，并且由NotesList中的方法处理上下文菜单。
         */
        getListView().setOnCreateContextMenuListener(this);

        // 加载笔记数据
        loadNotes();
    }

    /**
     * 加载笔记数据到列表
     * 根据搜索条件、分类筛选条件和待办筛选条件查询数据库并更新列表显示
     */
    private void loadNotes() {
        // 构建查询条件
        StringBuilder selectionBuilder = new StringBuilder();
        java.util.ArrayList<String> selectionArgsList = new java.util.ArrayList<String>();

        // 1. 添加搜索条件
        if (!TextUtils.isEmpty(mSearchQuery)) {
            selectionBuilder.append("(")
                    .append(NotePad.Notes.COLUMN_NAME_TITLE)
                    .append(" LIKE ? OR ")
                    .append(NotePad.Notes.COLUMN_NAME_NOTE)
                    .append(" LIKE ?)")
                    .append(" AND ");
            selectionArgsList.add("%" + mSearchQuery + "%");
            selectionArgsList.add("%" + mSearchQuery + "%");
        }

        // 2. 添加分类筛选条件
        if (mCurrentFilterCategoryId != -1) {
            selectionBuilder.append(NotePad.Notes.COLUMN_NAME_CATEGORY_ID)
                    .append(" = ?")
                    .append(" AND ");
            selectionArgsList.add(String.valueOf(mCurrentFilterCategoryId));
        }

        // 3. 添加待办筛选条件
        if (mShowOnlyTodos) {
            selectionBuilder.append(NotePad.Notes.COLUMN_NAME_IS_TODO)
                    .append(" = 1")
                    .append(" AND ")
                    // 只显示未完成的待办事项
                    .append(NotePad.Notes.COLUMN_NAME_TODO_STATUS)
                    .append(" = ")
                    .append(NotePad.TODO_STATUS_NOT_STARTED)
                    .append(" AND ");
        }

        // 移除最后的" AND "（如果有）
        String selection = selectionBuilder.toString();
        if (selection.endsWith(" AND ")) {
            selection = selection.substring(0, selection.length() - 5);
        }
        if (selection.length() == 0) {
            selection = null;
        }

        // 转换selectionArgs为数组
        String[] selectionArgs = null;
        if (!selectionArgsList.isEmpty()) {
            selectionArgs = selectionArgsList.toArray(new String[selectionArgsList.size()]);
        }

        // 确定排序方式：待办事项按截止日期和优先级排序，其他按修改时间排序
        String sortOrder;
        if (mShowOnlyTodos) {
            sortOrder = NotePad.Notes.TODO_DEFAULT_SORT_ORDER;
        } else {
            sortOrder = NotePad.Notes.DEFAULT_SORT_ORDER;
        }

        /* 执行托管查询。当需要时，Activity会处理关闭和重新查询游标。
         *
         * 请注意关于在UI线程上执行Provider操作的说明。
         */
        Cursor cursor = managedQuery(
                getIntent().getData(),            // 使用Provider的默认内容URI
                PROJECTION,                       // 返回每条笔记的ID和标题
                selection,                        // 组合的查询条件
                selectionArgs,                    // 查询参数
                sortOrder                         // 使用默认排序顺序
        );

        /*
         * 以下两个数组创建了游标中的列与ListView中项目的视图ID之间的"映射"。
         * dataColumns数组中的每个元素表示一个列名；
         * viewID数组中的每个元素表示一个视图的ID。
         * SimpleCursorAdapter按升序映射它们，以确定每列值将出现在ListView中的位置。
         */

        // 要在视图中显示的游标列名
        String[] dataColumns = {
                NotePad.Notes.COLUMN_NAME_TITLE,
                NotePad.Notes.COLUMN_NAME_CREATE_DATE
        } ;

        // 将显示游标列的视图ID
        int[] viewIDs = {
                android.R.id.text1,
                android.R.id.text2
        };

        // 为ListView创建后端适配器
        SimpleCursorAdapter adapter
                = new SimpleCursorAdapter(
                this,                             // ListView的上下文
                R.layout.noteslist_item,          // 指向列表项XML
                cursor,                           // 从游标获取项目
                dataColumns,
                viewIDs
        );

        // 添加自定义ViewBinder来处理待办事项的显示
        adapter.setViewBinder(new SimpleCursorAdapter.ViewBinder() {
            @Override
            public boolean setViewValue(View view, Cursor cursor, int columnIndex) {
                int viewId = view.getId();

                if (viewId == android.R.id.text2) {
                    TextView textView = (TextView) view;
                    long timestamp = cursor.getLong(columnIndex);

                    // 格式化时间戳为可读格式
                    String formattedTime = formatTimestamp(timestamp);
                    textView.setText(formattedTime);
                    return true;
                }

                // 处理待办相关视图
                if (viewId == R.id.todo_checkbox) {
                    CheckBox checkBox = (CheckBox) view;
                    int isTodo = cursor.getInt(COLUMN_INDEX_IS_TODO);
                    int todoStatus = cursor.getInt(COLUMN_INDEX_TODO_STATUS);

                    if (isTodo == 1) {
                        checkBox.setVisibility(View.VISIBLE);
                        checkBox.setChecked(todoStatus == NotePad.TODO_STATUS_COMPLETED);

                        // 设置待办状态切换监听器
                        final long noteId = cursor.getLong(cursor.getColumnIndex(NotePad.Notes._ID));
                        checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                            @Override
                            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                                updateTodoStatus(noteId, isChecked);
                            }
                        });
                    } else {
                        checkBox.setVisibility(View.GONE);
                        checkBox.setOnCheckedChangeListener(null);
                    }
                    return true;
                } else if (viewId == R.id.priority_indicator) {
                    View priorityView = view;
                    int isTodo = cursor.getInt(COLUMN_INDEX_IS_TODO);

                    if (isTodo == 1) {
                        priorityView.setVisibility(View.VISIBLE);
                        int priority = cursor.getInt(COLUMN_INDEX_TODO_PRIORITY);

                        // 根据优先级设置颜色
                        int color;
                        switch (priority) {
                            case NotePad.TODO_PRIORITY_HIGH:
                                color = getResources().getColor(android.R.color.holo_red_light);
                                break;
                            case NotePad.TODO_PRIORITY_MEDIUM:
                                color = getResources().getColor(android.R.color.holo_orange_light);
                                break;
                            case NotePad.TODO_PRIORITY_LOW:
                                color = getResources().getColor(android.R.color.holo_green_light);
                                break;
                            default:
                                color = getResources().getColor(android.R.color.holo_green_light);
                        }
                        priorityView.setBackgroundColor(color);
                    } else {
                        priorityView.setVisibility(View.GONE);
                    }
                    return true;
                } else if (viewId == R.id.todo_info_layout) {
                    View todoInfoLayout = view;
                    int isTodo = cursor.getInt(COLUMN_INDEX_IS_TODO);

                    if (isTodo == 1) {
                        todoInfoLayout.setVisibility(View.VISIBLE);

                        // 设置截止日期
                        TextView dueDateText = (TextView) todoInfoLayout.findViewById(R.id.due_date_text);
                        long dueDate = cursor.getLong(COLUMN_INDEX_TODO_DUE_DATE);
                        if (dueDate > 0) {
                            dueDateText.setText("截止: " + formatDate(dueDate));
                        } else {
                            dueDateText.setText("无截止日期");
                        }

                        // 设置优先级
                        TextView priorityText = (TextView) todoInfoLayout.findViewById(R.id.priority_text);
                        int priority = cursor.getInt(COLUMN_INDEX_TODO_PRIORITY);
                        String priorityStr;
                        switch (priority) {
                            case NotePad.TODO_PRIORITY_HIGH:
                                priorityStr = "高优先级";
                                break;
                            case NotePad.TODO_PRIORITY_MEDIUM:
                                priorityStr = "中优先级";
                                break;
                            case NotePad.TODO_PRIORITY_LOW:
                                priorityStr = "低优先级";
                                break;
                            default:
                                priorityStr = "中优先级";
                        }
                        priorityText.setText(priorityStr);
                    } else {
                        todoInfoLayout.setVisibility(View.GONE);
                    }
                    return true;
                }

                return false;
            }
        });

        // 将ListView的适配器设置为刚刚创建的游标适配器
        setListAdapter(adapter);

        // 更新界面标题，显示当前筛选状态
        updateTitle();
    }

    /**
     * 更新待办事项的完成状态
     */
    private void updateTodoStatus(long noteId, boolean isCompleted) {
        ContentValues values = new ContentValues();
        values.put(NotePad.Notes.COLUMN_NAME_TODO_STATUS,
                isCompleted ? NotePad.TODO_STATUS_COMPLETED : NotePad.TODO_STATUS_NOT_STARTED);
        values.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, System.currentTimeMillis());

        Uri uri = ContentUris.withAppendedId(NotePad.Notes.CONTENT_URI, noteId);
        getContentResolver().update(uri, values, null, null);
    }

    /**
     * 将时间戳格式化为可读的日期时间字符串
     * @param timestamp 时间戳（毫秒）
     * @return 格式化后的日期时间字符串
     */
    private String formatTimestamp(long timestamp) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            return sdf.format(new Date(timestamp));
        } catch (Exception e) {
            return String.valueOf(timestamp);
        }
    }

    /**
     * 将时间戳格式化为日期字符串
     */
    private String formatDate(long timestamp) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            return sdf.format(new Date(timestamp));
        } catch (Exception e) {
            return String.valueOf(timestamp);
        }
    }

    /**
     * 更新Activity标题，显示当前筛选状态
     */
    private void updateTitle() {
        if (mCurrentFilterCategoryId == -1 && !mShowOnlyTodos) {
            setTitle(getString(R.string.title_notes_list));
        } else {
            StringBuilder titleBuilder = new StringBuilder(getString(R.string.title_notes_list));

            if (mCurrentFilterCategoryId != -1) {
                titleBuilder.append(" - ").append(mCurrentFilterCategoryName);
            }

            if (mShowOnlyTodos) {
                titleBuilder.append(" [待办事项]");
            }

            setTitle(titleBuilder.toString());
        }
    }

    /**
     * 当用户为此Activity首次点击设备的菜单按钮时调用。
     */
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.list_options_menu, menu);

        // 设置搜索菜单项
        MenuItem searchItem = menu.findItem(R.id.menu_search);
        mSearchView = (SearchView) searchItem.getActionView();
        if (mSearchView != null) {
            mSearchView.setQueryHint(getString(R.string.search_hint));
            searchItem.expandActionView();

            if (!TextUtils.isEmpty(mSearchQuery)) {
                mSearchView.setQuery(mSearchQuery, false);
            }

            mSearchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
                @Override
                public boolean onQueryTextSubmit(String query) {
                    performSearch(query);
                    mSearchView.clearFocus();
                    return true;
                }

                @Override
                public boolean onQueryTextChange(String newText) {
                    return false;
                }
            });

            mSearchView.setOnCloseListener(new SearchView.OnCloseListener() {
                @Override
                public boolean onClose() {
                    clearSearch();
                    return false;
                }
            });

            mSearchView.setOnQueryTextFocusChangeListener(new View.OnFocusChangeListener() {
                @Override
                public void onFocusChange(View v, boolean hasFocus) {
                    if (!hasFocus && TextUtils.isEmpty(mSearchView.getQuery())) {
                        clearSearch();
                    }
                }
            });
        }



        Intent intent = new Intent(null, getIntent().getData());
        intent.addCategory(Intent.CATEGORY_ALTERNATIVE);
        menu.addIntentOptions(Menu.CATEGORY_ALTERNATIVE, 0, 0,
                new ComponentName(this, NotesList.class), null, intent, 0, null);

        return super.onCreateOptionsMenu(menu);
    }

    /**
     * 在显示菜单之前准备菜单项的状态
     */
    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        super.onPrepareOptionsMenu(menu);

        ClipboardManager clipboard = (ClipboardManager)
                getSystemService(Context.CLIPBOARD_SERVICE);
        MenuItem mPasteItem = menu.findItem(R.id.menu_paste);
        mPasteItem.setEnabled(clipboard.hasPrimaryClip());

        MenuItem filterItem = menu.findItem(R.id.menu_filter_category);
        MenuItem clearFilterItem = menu.findItem(R.id.menu_clear_filter);

        if (mCurrentFilterCategoryId == -1) {
            filterItem.setVisible(true);
            filterItem.setTitle(getString(R.string.filter_by_category));
            clearFilterItem.setVisible(false);
        } else {
            filterItem.setVisible(true);
            filterItem.setTitle(String.format("筛选: %s", mCurrentFilterCategoryName));
            clearFilterItem.setVisible(true);
        }

        // 更新待办筛选菜单项状态
        MenuItem todoFilterItem = menu.findItem(R.id.menu_filter_todo);
        if (todoFilterItem != null) {
            todoFilterItem.setChecked(mShowOnlyTodos);
        }

        final boolean haveItems = getListAdapter().getCount() > 0;

        if (haveItems) {
            Uri uri = ContentUris.withAppendedId(getIntent().getData(), getSelectedItemId());
            Intent[] specifics = new Intent[1];
            specifics[0] = new Intent(Intent.ACTION_EDIT, uri);
            MenuItem[] items = new MenuItem[1];
            Intent intent = new Intent(null, uri);
            intent.addCategory(Intent.CATEGORY_ALTERNATIVE);
            menu.addIntentOptions(
                    Menu.CATEGORY_ALTERNATIVE,
                    Menu.NONE,
                    Menu.NONE,
                    null,
                    specifics,
                    intent,
                    Menu.NONE,
                    items
            );

            if (items[0] != null) {
                items[0].setShortcut('1', 'e');
            }
        } else {
            menu.removeGroup(Menu.CATEGORY_ALTERNATIVE);
        }

        return true;
    }

    /**
     * 执行搜索操作
     */
    private void performSearch(String query) {
        if (TextUtils.isEmpty(query)) {
            clearSearch();
        } else {
            mSearchQuery = query;
            loadNotes();
        }
    }

    /**
     * 清除搜索条件，显示所有笔记
     */
    private void clearSearch() {
        mSearchQuery = null;
        loadNotes();
    }

    /**
     * 清除分类筛选，显示所有笔记
     */
    private void clearCategoryFilter() {
        mCurrentFilterCategoryId = -1;
        mCurrentFilterCategoryName = "";
        loadNotes();
    }

    /**
     * 切换待办事项筛选
     */
    private void toggleTodoFilter() {
        mShowOnlyTodos = !mShowOnlyTodos;
        loadNotes();
    }

    /**
     * 显示分类筛选对话框
     */
    private void showCategoryFilterDialog() {
        Cursor cursor = getContentResolver().query(
                NotePad.Categories.CONTENT_URI,
                new String[] {
                        NotePad.Categories._ID,
                        NotePad.Categories.COLUMN_NAME_CATEGORY_NAME
                },
                null,
                null,
                NotePad.Categories.COLUMN_NAME_CATEGORY_NAME + " ASC"
        );

        if (cursor == null) {
            return;
        }

        String[] categoryNames = new String[cursor.getCount() + 1];
        final long[] categoryIds = new long[cursor.getCount() + 1];

        categoryNames[0] = getString(R.string.all_categories);
        categoryIds[0] = -1;

        int i = 1;
        while (cursor.moveToNext()) {
            categoryNames[i] = cursor.getString(1);
            categoryIds[i] = cursor.getLong(0);
            i++;
        }
        cursor.close();

        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.filter_by_category));

        int selectedIndex = 0;
        for (int j = 0; j < categoryIds.length; j++) {
            if (categoryIds[j] == mCurrentFilterCategoryId) {
                selectedIndex = j;
                break;
            }
        }

        builder.setSingleChoiceItems(categoryNames, selectedIndex,
                new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        mCurrentFilterCategoryId = categoryIds[which];
                        if (which == 0) {
                            mCurrentFilterCategoryName = "";
                        } else {
                            mCurrentFilterCategoryName = categoryNames[which];
                        }
                        loadNotes();
                        dialog.dismiss();
                    }
                });

        builder.setNegativeButton(android.R.string.cancel, null);
        builder.show();
    }

    /**
     * 当用户从菜单中选择一个选项时调用
     */
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.menu_add) {
            startActivity(new Intent(Intent.ACTION_INSERT, getIntent().getData()));
            return true;
        } else if (id == R.id.menu_paste) {
            startActivity(new Intent(Intent.ACTION_PASTE, getIntent().getData()));
            return true;
        } else if (id == R.id.menu_categories) {
            startActivity(new Intent(this, CategoriesActivity.class));
            return true;
        } else if (id == R.id.menu_filter_category) {
            showCategoryFilterDialog();
            return true;
        } else if (id == R.id.menu_clear_filter) {
            clearCategoryFilter();
            return true;
        } else if (id == R.id.menu_filter_todo) {
            toggleTodoFilter();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    /**
     * 当用户在列表中上下文点击笔记时调用
     */
    @Override
    public void onCreateContextMenu(ContextMenu menu, View view, ContextMenuInfo menuInfo) {
        AdapterView.AdapterContextMenuInfo info;

        try {
            info = (AdapterView.AdapterContextMenuInfo) menuInfo;
        } catch (ClassCastException e) {
            Log.e(TAG, "bad menuInfo", e);
            return;
        }

        Cursor cursor = (Cursor) getListAdapter().getItem(info.position);

        if (cursor == null) {
            return;
        }

        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.list_context_menu, menu);

        menu.setHeaderTitle(cursor.getString(COLUMN_INDEX_TITLE));

        Intent intent = new Intent(null, Uri.withAppendedPath(getIntent().getData(),
                Integer.toString((int) info.id) ));
        intent.addCategory(Intent.CATEGORY_ALTERNATIVE);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        menu.addIntentOptions(Menu.CATEGORY_ALTERNATIVE, 0, 0,
                new ComponentName(this, NotesList.class), null, intent, 0, null);
    }

    /**
     * 当用户从上下文菜单中选择一个项目时调用
     */
    @Override
    public boolean onContextItemSelected(MenuItem item) {
        AdapterView.AdapterContextMenuInfo info;

        try {
            info = (AdapterView.AdapterContextMenuInfo) item.getMenuInfo();
        } catch (ClassCastException e) {
            Log.e(TAG, "bad menuInfo", e);
            return false;
        }

        Uri noteUri = ContentUris.withAppendedId(getIntent().getData(), info.id);

        int id = item.getItemId();
        if (id == R.id.context_open) {
            startActivity(new Intent(Intent.ACTION_EDIT, noteUri));
            return true;
        } else if (id == R.id.context_copy) {
            ClipboardManager clipboard = (ClipboardManager)
                    getSystemService(Context.CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(ClipData.newUri(
                    getContentResolver(),
                    "Note",
                    noteUri));
            return true;
        } else if (id == R.id.context_delete) {
            getContentResolver().delete(noteUri, null, null);
            return true;
        }

        return super.onContextItemSelected(item);
    }

    /**
     * 当用户点击显示列表中的笔记时调用
     */
    @Override
    protected void onListItemClick(ListView l, View v, int position, long id) {
        Uri uri = ContentUris.withAppendedId(getIntent().getData(), id);
        String action = getIntent().getAction();

        if (Intent.ACTION_PICK.equals(action) || Intent.ACTION_GET_CONTENT.equals(action)) {
            setResult(RESULT_OK, new Intent().setData(uri));
        } else {
            startActivity(new Intent(Intent.ACTION_EDIT, uri));
        }
    }

    /**
     * 当Activity恢复时调用，重新加载数据以反映可能的变化
     */
    @Override
    protected void onResume() {
        super.onResume();
        loadNotes();
    }
}