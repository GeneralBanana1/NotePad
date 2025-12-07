package com.example.android.notepad;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.DialogInterface;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.Toast;

/**
 * 分类管理Activity
 * 提供对笔记分类的增删改查功能
 *
 * 主要功能：
 * 1. 显示所有分类列表
 * 2. 添加新分类
 * 3. 编辑现有分类名称
 * 4. 删除分类（自动处理笔记迁移到默认分类）
 * 5. 防止删除默认分类
 *
 * 注意：分类ID为1的是"默认"分类，这是系统内置的，不能删除
 *
 * 数据流程：
 * 所有操作通过ContentProvider访问分类表和笔记表
 * 删除分类时，会自动将使用该分类的笔记迁移到默认分类
 */
public class CategoriesActivity extends Activity {
    // 日志标签
    private static final String TAG = "CategoriesActivity";

    // 界面控件
    private ListView mListView;          // 分类列表视图
    private SimpleCursorAdapter mAdapter; // 分类列表适配器

    // 常量定义
    private static final long DEFAULT_CATEGORY_ID = 1; // 默认分类的ID

    /**
     * 当Activity创建时调用
     * 初始化界面和加载分类数据
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 设置布局
        setContentView(R.layout.categories_list);

        // 启用ActionBar的返回按钮
        if (getActionBar() != null) {
            getActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // 初始化界面控件
        initViews();

        // 加载分类数据
        loadCategories();

        // 设置列表项点击事件 - 编辑分类
        setupItemClickListeners();
    }

    /**
     * 初始化界面控件
     */
    private void initViews() {
        mListView = (ListView) findViewById(R.id.categories_list);
    }

    /**
     * 设置列表项点击和长按事件
     */
    private void setupItemClickListeners() {
        // 设置长按事件 - 删除分类
        mListView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                // 显示删除确认对话框
                showDeleteCategoryDialog(id);
                return true; // 消费事件，防止触发点击事件
            }
        });

        // 设置点击事件 - 编辑分类
        mListView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                // 显示编辑分类对话框
                showEditCategoryDialog(id);
            }
        });
    }

    /**
     * 从数据库加载分类数据并显示在列表中
     * 使用ContentProvider查询分类表
     */
    private void loadCategories() {
        // 查询条件：按照分类名称升序排列
        String sortOrder = NotePad.Categories.COLUMN_NAME_CATEGORY_NAME + " ASC";

        // 通过ContentResolver查询分类数据
        Cursor cursor = getContentResolver().query(
                NotePad.Categories.CONTENT_URI,                     // 分类表URI
                new String[] {                                      // 需要查询的列
                        NotePad.Categories._ID,                     // 分类ID
                        NotePad.Categories.COLUMN_NAME_CATEGORY_NAME // 分类名称
                },
                null,                                               // 没有WHERE条件
                null,                                               // 没有WHERE参数
                sortOrder                                           // 排序方式
        );

        // 创建SimpleCursorAdapter适配器
        mAdapter = new SimpleCursorAdapter(
                this,                                               // 上下文
                android.R.layout.simple_list_item_1,               // 列表项布局（系统默认）
                cursor,                                             // 数据游标
                new String[] { NotePad.Categories.COLUMN_NAME_CATEGORY_NAME }, // 数据列名
                new int[] { android.R.id.text1 },                  // 对应的TextView ID
                0                                                   // 标志位
        );

        // 设置适配器到ListView
        mListView.setAdapter(mAdapter);

        // 注意：SimpleCursorAdapter会自动管理Cursor，不需要手动关闭
        // 当Activity销毁时，Adapter会自动关闭Cursor
    }

    /**
     * 创建菜单
     * @param menu 菜单对象
     * @return 是否显示菜单
     */
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // 从XML文件加载菜单
        getMenuInflater().inflate(R.menu.categories_menu, menu);
        return true;
    }

    /**
     * 处理菜单项点击事件
     * @param item 被点击的菜单项
     * @return 是否处理了菜单项点击
     */
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == android.R.id.home) {
            // 处理ActionBar的返回按钮点击
            finish();
            return true;
        } else if (id == R.id.menu_add_category) {
            // 点击"添加分类"菜单项
            showAddCategoryDialog();
            return true;
        }

        // 其他菜单项交给父类处理
        return super.onOptionsItemSelected(item);
    }

    /**
     * 显示添加分类的对话框
     * 用户输入分类名称后，保存到数据库
     */
    private void showAddCategoryDialog() {
        // 创建输入框
        final EditText input = new EditText(this);
        input.setHint(getString(R.string.category_name_hint));
        // 修复中文输入问题：设置输入类型为文本，允许中文输入
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);

        // 创建对话框
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.add_category))    // 设置标题
                .setView(input)                                // 设置输入框
                .setPositiveButton(getString(R.string.button_ok), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        // 获取用户输入的分类名称
                        String categoryName = input.getText().toString().trim();

                        // 验证输入是否为空
                        if (TextUtils.isEmpty(categoryName)) {
                            Toast.makeText(CategoriesActivity.this,
                                    getString(R.string.category_name_empty),
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            // 保存分类到数据库
                            addCategory(categoryName);
                        }
                    }
                })
                .setNegativeButton(android.R.string.cancel, null) // 取消按钮
                .show(); // 显示对话框
    }

    /**
     * 显示编辑分类的对话框
     * @param categoryId 要编辑的分类ID
     */
    private void showEditCategoryDialog(final long categoryId) {
        // 获取当前分类名称
        String currentName = "";

        // 通过ContentResolver查询指定分类
        Cursor cursor = getContentResolver().query(
                ContentUris.withAppendedId(NotePad.Categories.CONTENT_URI, categoryId),
                new String[] { NotePad.Categories.COLUMN_NAME_CATEGORY_NAME },
                null, null, null
        );

        // 读取分类名称
        if (cursor != null && cursor.moveToFirst()) {
            currentName = cursor.getString(0);
            cursor.close();
        }

        // 创建输入框，并设置当前分类名称
        final EditText input = new EditText(this);
        input.setText(currentName);
        input.setHint(getString(R.string.category_name_hint));
        // 修复中文输入问题：设置输入类型为文本，允许中文输入
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);

        // 创建对话框
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.edit_category))    // 设置标题
                .setView(input)                                 // 设置输入框
                .setPositiveButton(getString(R.string.button_ok), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        // 获取用户输入的新名称
                        String newName = input.getText().toString().trim();

                        // 验证输入是否为空
                        if (TextUtils.isEmpty(newName)) {
                            Toast.makeText(CategoriesActivity.this,
                                    getString(R.string.category_name_empty),
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            // 更新分类名称
                            updateCategory(categoryId, newName);
                        }
                    }
                })
                .setNegativeButton(android.R.string.cancel, null) // 取消按钮
                .show(); // 显示对话框
    }

    /**
     * 显示删除分类的确认对话框
     * @param categoryId 要删除的分类ID
     */
    private void showDeleteCategoryDialog(final long categoryId) {
        // 特殊处理：禁止删除默认分类（ID=1）
        if (categoryId == DEFAULT_CATEGORY_ID) {
            Toast.makeText(this, "默认分类不能删除", Toast.LENGTH_SHORT).show();
            return;
        }

        // 检查是否有笔记使用这个分类
        boolean hasNotes = checkCategoryHasNotes(categoryId);

        // 根据是否有笔记使用，显示不同的提示信息
        String message = hasNotes ?
                getString(R.string.delete_category_with_notes) :
                getString(R.string.delete_category_confirm);

        // 创建确认对话框
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.delete_category))   // 设置标题
                .setMessage(message)                            // 设置提示信息
                .setPositiveButton(getString(R.string.button_ok), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        // 执行删除操作
                        deleteCategory(categoryId);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null) // 取消按钮
                .show(); // 显示对话框
    }

    /**
     * 检查分类是否被笔记使用
     * @param categoryId 分类ID
     * @return true表示有笔记使用这个分类，false表示没有
     */
    private boolean checkCategoryHasNotes(long categoryId) {
        Cursor noteCheck = null;
        boolean hasNotes = false;

        try {
            // 查询是否有笔记使用这个分类
            noteCheck = getContentResolver().query(
                    NotePad.Notes.CONTENT_URI,
                    new String[] { NotePad.Notes._ID },
                    NotePad.Notes.COLUMN_NAME_CATEGORY_ID + " = ?",
                    new String[] { String.valueOf(categoryId) },
                    null
            );

            // 检查查询结果
            hasNotes = noteCheck != null && noteCheck.getCount() > 0;
        } catch (Exception e) {
            Log.e(TAG, "检查分类是否有笔记时出错", e);
        } finally {
            // 关闭Cursor
            if (noteCheck != null) {
                noteCheck.close();
            }
        }

        return hasNotes;
    }

    /**
     * 添加新分类到数据库
     * @param name 分类名称
     */
    private void addCategory(String name) {
        try {
            // 创建ContentValues存储要插入的数据
            ContentValues values = new ContentValues();
            values.put(NotePad.Categories.COLUMN_NAME_CATEGORY_NAME, name); // 分类名称
            values.put(NotePad.Categories.COLUMN_NAME_CREATE_DATE, System.currentTimeMillis()); // 创建时间

            // 通过ContentResolver插入数据
            getContentResolver().insert(NotePad.Categories.CONTENT_URI, values);

            // 刷新分类列表
            loadCategories();

            // 显示成功提示
            Toast.makeText(this, getString(R.string.category_add_success), Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            // 记录错误日志
            Log.e(TAG, "添加分类失败", e);

            // 显示错误提示
            Toast.makeText(this, "添加失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 更新分类名称
     * @param categoryId 分类ID
     * @param newName 新的分类名称
     */
    private void updateCategory(long categoryId, String newName) {
        try {
            // 创建ContentValues存储要更新的数据
            ContentValues values = new ContentValues();
            values.put(NotePad.Categories.COLUMN_NAME_CATEGORY_NAME, newName); // 新的分类名称

            // 构建要更新的分类URI
            Uri categoryUri = ContentUris.withAppendedId(NotePad.Categories.CONTENT_URI, categoryId);

            // 通过ContentResolver更新数据
            getContentResolver().update(
                    categoryUri,    // 要更新的分类URI
                    values,         // 更新的数据
                    null,           // WHERE条件（使用URI中的ID）
                    null            // WHERE参数
            );

            // 刷新分类列表
            loadCategories();

            // 显示成功提示
            Toast.makeText(this, getString(R.string.category_update_success), Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            // 记录错误日志
            Log.e(TAG, "更新分类失败", e);

            // 显示错误提示
            Toast.makeText(this, "更新失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 删除分类
     * @param categoryId 要删除的分类ID
     */
    private void deleteCategory(long categoryId) {
        try {
            // 步骤1：如果有笔记使用这个分类，将它们移动到默认分类
            moveNotesToDefaultCategory(categoryId);

            // 步骤2：删除分类
            Uri categoryUri = ContentUris.withAppendedId(NotePad.Categories.CONTENT_URI, categoryId);
            getContentResolver().delete(
                    categoryUri,    // 要删除的分类URI
                    null,           // WHERE条件（使用URI中的ID）
                    null            // WHERE参数
            );

            // 步骤3：刷新分类列表
            loadCategories();

            // 步骤4：显示成功提示
            Toast.makeText(this, getString(R.string.category_delete_success), Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            // 记录错误日志
            Log.e(TAG, "删除分类失败", e);

            // 显示错误提示
            Toast.makeText(this, "删除失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 将指定分类下的所有笔记迁移到默认分类
     * @param fromCategoryId 源分类ID
     */
    private void moveNotesToDefaultCategory(long fromCategoryId) {
        // 创建ContentValues，将category_id设置为默认分类ID
        ContentValues updateValues = new ContentValues();
        updateValues.put(NotePad.Notes.COLUMN_NAME_CATEGORY_ID, DEFAULT_CATEGORY_ID);

        // 通过ContentResolver更新数据
        getContentResolver().update(
                NotePad.Notes.CONTENT_URI,                      // 笔记表URI
                updateValues,                                   // 更新的数据
                NotePad.Notes.COLUMN_NAME_CATEGORY_ID + " = ?", // WHERE条件：原分类ID
                new String[] { String.valueOf(fromCategoryId) } // WHERE参数
        );
    }

    /**
     * 当Activity重新获得焦点时调用
     * 重新加载数据以确保显示最新信息
     */
    @Override
    protected void onResume() {
        super.onResume();
        // 重新加载分类数据
        loadCategories();
    }

    /**
     * 当Activity销毁时调用
     * 清理资源
     */
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 注意：SimpleCursorAdapter会自动管理Cursor，这里不需要额外清理
    }
}