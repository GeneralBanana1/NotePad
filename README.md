## 一.初始应用的功能



### 1.新建笔记和编辑笔记



(1)在主界面点击红色矩形所示按钮，新建笔记并进入编辑界面

[![Alt Text](https://github.com/loginView/Android-NotePad-Project/raw/master/%E8%BF%90%E8%A1%8C%E7%BB%93%E6%9E%9C%E6%88%AA%E5%9B%BE/%E5%88%9D%E5%A7%8B%E5%BA%94%E7%94%A8%E5%8A%9F%E8%83%BD1.1.png)](https://github.com/loginView/Android-NotePad-Project/blob/master/运行结果截图/初始应用功能1.1.png)

(2)进入笔记编辑界面后，可进行笔记编辑

[![Alt Text](https://github.com/loginView/Android-NotePad-Project/raw/master/%E8%BF%90%E8%A1%8C%E7%BB%93%E6%9E%9C%E6%88%AA%E5%9B%BE/%E5%88%9D%E5%A7%8B%E5%BA%94%E7%94%A8%E5%8A%9F%E8%83%BD1.2.png)](https://github.com/loginView/Android-NotePad-Project/blob/master/运行结果截图/初始应用功能1.2.png)

### 2.编辑标题



(1)在笔记编辑界面中点击菜单，显示的菜单条目中有“Edit title”

[![Alt Text](https://github.com/loginView/Android-NotePad-Project/raw/master/%E8%BF%90%E8%A1%8C%E7%BB%93%E6%9E%9C%E6%88%AA%E5%9B%BE/%E5%88%9D%E5%A7%8B%E5%BA%94%E7%94%A8%E5%8A%9F%E8%83%BD2.1.png)](https://github.com/loginView/Android-NotePad-Project/blob/master/运行结果截图/初始应用功能2.1.png)

(2)点击“Edit title”，可编辑笔记标题

[![Alt Text](https://github.com/loginView/Android-NotePad-Project/raw/master/%E8%BF%90%E8%A1%8C%E7%BB%93%E6%9E%9C%E6%88%AA%E5%9B%BE/%E5%88%9D%E5%A7%8B%E5%BA%94%E7%94%A8%E5%8A%9F%E8%83%BD2.2.png)](https://github.com/loginView/Android-NotePad-Project/blob/master/运行结果截图/初始应用功能2.2.png)

### 3.笔记列表



在进行笔记的新建和编辑后，在主界面中呈现笔记列表。在初始应用中背景颜色为黑色，字体颜色为白色，且笔记列表中的每个条目都只显示笔记标题

[![Alt Text](https://github.com/loginView/Android-NotePad-Project/raw/master/%E8%BF%90%E8%A1%8C%E7%BB%93%E6%9E%9C%E6%88%AA%E5%9B%BE/%E5%88%9D%E5%A7%8B%E5%BA%94%E7%94%A8%E5%8A%9F%E8%83%BD3.png)](https://github.com/loginView/Android-NotePad-Project/blob/master/运行结果截图/初始应用功能3.png)

# 二.新增功能

### 1.时间显示

![image-20251208220356617](C:\Users\15814\AppData\Roaming\Typora\typora-user-images\image-20251208220356617.png)

**核心代码：**

**在主界面NotesList类的loadNotes方法中加载数据时新增创建时间对应的列名**

```java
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
```

**在布局中新增一个textview用于显示时间**

```xml
<TextView
    android:id="@android:id/text1"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:textAppearance="?android:attr/textAppearanceLarge"
    android:gravity="center_vertical"
    android:paddingLeft="5dip"
    android:singleLine="true" />

<TextView
    android:id="@android:id/text2"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:textAppearance="?android:attr/textAppearanceSmall"
    android:textColor="?android:attr/textColorSecondary"
    android:paddingLeft="5dip"
    android:singleLine="true" />
```

### 2.搜索

**点击搜索按钮会展开搜索框，支持模糊搜索**

![image-20251208222529649](C:\Users\15814\AppData\Roaming\Typora\typora-user-images\image-20251208222529649.png)

![image-20251208222551158](C:\Users\15814\AppData\Roaming\Typora\typora-user-images\image-20251208222551158.png)

**若有文字点击叉键则清空输入框，无文字则清空搜索重载默认数据**

![image-20251208222626263](C:\Users\15814\AppData\Roaming\Typora\typora-user-images\image-20251208222626263.png)

**核心代码**

**新建一个SearchView对象，**

**在主界面NotesList类的onCreateOptionsMenu方法中加载这个对象并且获取其中的值调用搜所方法**

```java

 // 搜索框视图
    private SearchView mSearchView;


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
```

**在loadNotes中加入搜索条件**

```java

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
	………………
 }
```

**执行搜索相关语句**

```java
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
```

### 3.分类筛选

**主界面点击额外菜单可进入分类管理界面**

![image-20251208223047980](C:\Users\15814\AppData\Roaming\Typora\typora-user-images\image-20251208223047980.png)

**分类管理内自带操作说明，可对分类进行增删查改操作，系统自带默认分类，默认分类不可删除**

![image-20251208223134683](C:\Users\15814\AppData\Roaming\Typora\typora-user-images\image-20251208223134683.png)

![image-20251208223124317](C:\Users\15814\AppData\Roaming\Typora\typora-user-images\image-20251208223124317.png)

**点击红框处可退出回主界面**

![image-20251208223221405](C:\Users\15814\AppData\Roaming\Typora\typora-user-images\image-20251208223221405.png)

**笔记内有下拉框可以选择分类**

![image-20251208223325357](C:\Users\15814\AppData\Roaming\Typora\typora-user-images\image-20251208223325357.png)

**可以按分类筛选**

![image-20251208223301595](C:\Users\15814\AppData\Roaming\Typora\typora-user-images\image-20251208223301595.png)

![image-20251208223359521](C:\Users\15814\AppData\Roaming\Typora\typora-user-images\image-20251208223359521.png)

**筛选后在菜单显示清除筛选选项点击清除筛选**

![image-20251208223423764](C:\Users\15814\AppData\Roaming\Typora\typora-user-images\image-20251208223423764.png)



**契约类中信定义类别表，同时给笔记表加入类别id字段此处省略**

```java
/**
 * Categories表的契约
 */
public static final class Categories implements BaseColumns {

    // 此类无法被实例化
    private Categories() {}

    /**
     * 此提供器提供的表名
     */
    public static final String TABLE_NAME = "categories";

    /*
     * URI定义
     */

    /**
     * Categories URI的路径部分
     */
    private static final String PATH_CATEGORIES = "/categories";

    /**
     * Category ID URI的路径部分
     */
    private static final String PATH_CATEGORY_ID = "/categories/";

    /**
     * 在Category ID URI的路径部分中，分类ID段的相对位置（从0开始）
     */
    public static final int CATEGORY_ID_PATH_POSITION = 1;

    /**
     * 此表的内容URI
     */
    public static final Uri CONTENT_URI =  Uri.parse(SCHEME + AUTHORITY + PATH_CATEGORIES);

    /**
     * 单个分类的内容URI基础。调用者必须在此Uri后附加数字分类ID来检索分类
     */
    public static final Uri CONTENT_ID_URI_BASE
            = Uri.parse(SCHEME + AUTHORITY + PATH_CATEGORY_ID);

    /**
     * 单个分类（由其ID指定）的内容URI匹配模式。用于匹配传入的URI或构造Intent
     */
    public static final Uri CONTENT_ID_URI_PATTERN
            = Uri.parse(SCHEME + AUTHORITY + PATH_CATEGORY_ID + "/#");

    /*
     * MIME类型定义
     */

    /**
     * 提供分类目录的{@link #CONTENT_URI}的MIME类型
     */
    public static final String CONTENT_TYPE = "vnd.android.cursor.dir/vnd.google.category";

    /**
     * 单个分类的{@link #CONTENT_URI}子目录的MIME类型
     */
    public static final String CONTENT_ITEM_TYPE = "vnd.android.cursor.item/vnd.google.category";

    /*
     * 列定义
     */

    /**
     * 分类名称的列名
     * <P>类型：TEXT</P>
     */
    public static final String COLUMN_NAME_CATEGORY_NAME = "name";

    /**
     * 创建时间戳的列名
     * <P>类型：INTEGER（来自System.curentTimeMillis()的长整型）</P>
     */
    public static final String COLUMN_NAME_CREATE_DATE = "created";
}
```

**修改NotePadProvider对库表进行操作，这里主要展示新建分类表并将两表进行关联**

```java
/**
 * 数据库帮助类，负责打开、创建和升级数据库文件。
 * 设置为包内可见以便测试。
 */
static class DatabaseHelper extends SQLiteOpenHelper {
    DatabaseHelper(Context context) {
        // 调用父类构造器，请求使用默认的游标工厂
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    /**
     * 创建底层数据库，表名和列名来自 NotePad 契约类。
     * 修改：创建两张表（分类表和笔记表），并建立外键关系。
     * 修改：添加待办事项相关字段。
     */
    @Override
    public void onCreate(SQLiteDatabase db) {
        // 1. 创建分类表
        db.execSQL("CREATE TABLE " + NotePad.Categories.TABLE_NAME + " ("
                + NotePad.Categories._ID + " INTEGER PRIMARY KEY,"
                + NotePad.Categories.COLUMN_NAME_CATEGORY_NAME + " TEXT UNIQUE NOT NULL," // 名称唯一且非空
                + NotePad.Categories.COLUMN_NAME_CREATE_DATE + " INTEGER"
                + ");");

        // 2. 插入一个默认分类，ID 为 1
        ContentValues defaultCat = new ContentValues();
        defaultCat.put(NotePad.Categories.COLUMN_NAME_CATEGORY_NAME, "默认");
        defaultCat.put(NotePad.Categories.COLUMN_NAME_CREATE_DATE, System.currentTimeMillis());
        db.insert(NotePad.Categories.TABLE_NAME, null, defaultCat);

        // 3. 创建笔记表，包含指向分类表的外键和待办字段
        db.execSQL("CREATE TABLE " + NotePad.Notes.TABLE_NAME + " ("
                + NotePad.Notes._ID + " INTEGER PRIMARY KEY,"
                + NotePad.Notes.COLUMN_NAME_TITLE + " TEXT,"
                + NotePad.Notes.COLUMN_NAME_NOTE + " TEXT,"
                + NotePad.Notes.COLUMN_NAME_CREATE_DATE + " INTEGER,"
                + NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE + " INTEGER,"
                // category_id 作为外键，默认指向 ID 为 1 的"默认"分类
                + NotePad.Notes.COLUMN_NAME_CATEGORY_ID + " INTEGER DEFAULT 1,"
                // 新增：待办事项相关字段
                + NotePad.Notes.COLUMN_NAME_IS_TODO + " INTEGER DEFAULT 0," // 0:普通笔记, 1:待办事项
                + NotePad.Notes.COLUMN_NAME_TODO_STATUS + " INTEGER DEFAULT 0," // 0:未完成, 1:已完成
                + NotePad.Notes.COLUMN_NAME_TODO_PRIORITY + " INTEGER DEFAULT 1," // 0:低, 1:中, 2:高
                + NotePad.Notes.COLUMN_NAME_TODO_DUE_DATE + " INTEGER DEFAULT 0," // 截止日期时间戳，0表示无截止日期
                // 定义外键约束，确保 category_id 的值在分类表中存在
                + "FOREIGN KEY (" + NotePad.Notes.COLUMN_NAME_CATEGORY_ID + ") "
                + "REFERENCES " + NotePad.Categories.TABLE_NAME + "(" + NotePad.Categories._ID + ")"
                + ");");
    }
```

**CategoriesActivity  类别管理界面**

```java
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
```

**categories_list.xml类别管理布局**

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:padding="16dp"
    android:background="@android:color/white">

    <!-- 操作说明区域 -->
    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="操作说明："
        android:textSize="16sp"
        android:textStyle="bold"
        android:textColor="@android:color/black"
        android:layout_marginBottom="8dp" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="• 点击分类名称可编辑分类"
        android:textSize="14sp"
        android:layout_marginBottom="4dp" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="• 长按分类可删除分类"
        android:textSize="14sp"
        android:layout_marginBottom="16dp" />


    <!-- 分类列表 -->
    <ListView
        android:id="@+id/categories_list"
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1"
        android:divider="@android:color/darker_gray"
        android:dividerHeight="1dp" />

</LinearLayout>
```

categories_menu.xml类别管理菜单布局

```xml
<?xml version="1.0" encoding="utf-8"?>
<menu xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto">

    <item
        android:id="@+id/menu_add_category"
        android:icon="@android:drawable/ic_menu_add"
        android:showAsAction="ifRoom|withText"
        android:title="@string/add_category" />

</menu>
```

**在主界面loadNotes方法中加入筛选条件以及在菜单中加入相关操作**

```java
private void loadNotes() {
        // 2. 添加分类筛选条件
        if (mCurrentFilterCategoryId != -1) {
            selectionBuilder.append(NotePad.Notes.COLUMN_NAME_CATEGORY_ID)
                    .append(" = ?")
                    .append(" AND ");
            selectionArgsList.add(String.valueOf(mCurrentFilterCategoryId));
        }
    ………………
}


public boolean onPrepareOptionsMenu(Menu menu) {
      if (mCurrentFilterCategoryId == -1) {
            filterItem.setVisible(true);
            filterItem.setTitle(getString(R.string.filter_by_category));
            clearFilterItem.setVisible(false);
        } else {
            filterItem.setVisible(true);
            filterItem.setTitle(String.format("筛选: %s", mCurrentFilterCategoryName));
            clearFilterItem.setVisible(true);
        }
}
```

### 4.待办

**在新建或编辑时可以选择是否为待办事项**

![image-20251208224619539](C:\Users\15814\AppData\Roaming\Typora\typora-user-images\image-20251208224619539.png)

**可进行是否为待办事项的筛选，可同时进行分类筛选**

![image-20251208224643032](C:\Users\15814\AppData\Roaming\Typora\typora-user-images\image-20251208224643032.png)

**当待办已完成时待办筛选不会显示**

![image-20251208224722329](C:\Users\15814\AppData\Roaming\Typora\typora-user-images\image-20251208224722329.png)

![image-20251208224712085](C:\Users\15814\AppData\Roaming\Typora\typora-user-images\image-20251208224712085.png)



**核心代码**



**待办库表**

```java
/**
 * 是否为待办事项的列名
 * <P>类型：INTEGER (0: 普通笔记, 1: 待办事项)</P>
 */
public static final String COLUMN_NAME_IS_TODO = "is_todo";

/**
 * 待办状态的列名
 * <P>类型：INTEGER (0: 未完成, 1: 已完成)</P>
 */
public static final String COLUMN_NAME_TODO_STATUS = "todo_status";

/**
 * 待办优先级的列名
 * <P>类型：INTEGER (0: 低, 1: 中, 2: 高)</P>
 */
public static final String COLUMN_NAME_TODO_PRIORITY = "todo_priority";

/**
 * 待办截止日期的列名
 * <P>类型：INTEGER（时间戳，0表示无截止日期）</P>
 */
public static final String COLUMN_NAME_TODO_DUE_DATE = "todo_due_date";
```

**新增和编辑页面加入待办相关代码**

```java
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
```

**相关布局**

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="horizontal"
    android:padding="12dp"
    android:gravity="center_vertical"
    android:background="?android:attr/selectableItemBackground">

    <!-- 完成状态复选框 -->
    <CheckBox
        android:id="@+id/todo_checkbox"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_marginRight="12dp"/>

    <!-- 优先级颜色指示器 -->
    <View
        android:id="@+id/priority_color"
        android:layout_width="4dp"
        android:layout_height="32dp"
        android:layout_marginRight="12dp"
        android:background="#4CAF50"/>

    <LinearLayout
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:layout_weight="1"
        android:orientation="vertical">

        <!-- 待办标题 -->
        <TextView
            android:id="@+id/todo_title"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:textSize="16sp"
            android:textStyle="bold"
            android:singleLine="true"/>

        <!-- 截止日期和优先级 -->
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="horizontal"
            android:paddingTop="4dp">

            <!-- 截止日期 -->
            <LinearLayout
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:orientation="horizontal"
                android:layout_marginRight="12dp">

                <TextView
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="截止："
                    android:textSize="12sp"
                    android:textColor="#666"/>

                <TextView
                    android:id="@+id/todo_due_date"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:textSize="12sp"
                    android:textColor="#FF9800"/>
            </LinearLayout>

            <!-- 优先级 -->
            <TextView
                android:id="@+id/todo_priority"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:textSize="12sp"
                android:textColor="#2196F3"/>
        </LinearLayout>
    </LinearLayout>

    <!-- 更多操作按钮 -->
    <ImageButton
        android:id="@+id/todo_more_button"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:src="@android:drawable/ic_menu_more"
        android:background="?android:attr/selectableItemBackgroundBorderless"/>
</LinearLayout>
```

