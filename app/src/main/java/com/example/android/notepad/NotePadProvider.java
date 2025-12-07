package com.example.android.notepad;

import android.content.ClipDescription;
import android.content.ContentProvider;
import android.content.ContentProvider.PipeDataWriter;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.UriMatcher;
import android.content.res.AssetFileDescriptor;
import android.content.res.Resources;
import android.database.Cursor;
import android.database.SQLException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.provider.LiveFolders;
import android.text.TextUtils;
import android.util.Log;

import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.UnsupportedEncodingException;
import java.util.HashMap;

/**
 * 笔记应用的内容提供器 (ContentProvider)。
 * 提供对笔记数据库的访问。每条笔记包含标题、内容、创建时间和修改时间。
 * 新增功能：支持动态分类管理，通过独立的分类表(categories)和笔记外键(category_id)实现。
 * 新增功能：支持待办事项功能，包括待办状态、优先级和截止日期。
 */
public class NotePadProvider extends ContentProvider implements PipeDataWriter<Cursor> {
    // 用于调试和日志记录的标签
    private static final String TAG = "NotePadProvider";

    /**
     * 提供器使用的数据库名称
     */
    private static final String DATABASE_NAME = "note_pad.db";

    /**
     * 数据库版本。每次修改数据库结构（如表、列）时都必须递增此版本号。
     * 从 2 改为 4：v3 添加了单字段分类，v4 重构为独立的分类表。
     * 从 4 改为 5：v5 添加待办事项功能
     */
    private static final int DATABASE_VERSION = 5;

    /**
     * 用于从数据库选择列的投影映射（项目映射）。
     * 将查询请求中的列名映射到实际的数据库列名。
     */
    private static HashMap<String, String> sNotesProjectionMap;

    /**
     * 分类表的投影映射
     */
    private static HashMap<String, String> sCategoriesProjectionMap;

    /**
     * Live Folders（桌面小部件）功能的投影映射
     */
    private static HashMap<String, String> sLiveFolderProjectionMap;

    /**
     * 读取笔记内容时使用的标准列投影（选择哪些列）。
     */
    private static final String[] READ_NOTE_PROJECTION = new String[] {
            NotePad.Notes._ID,               // 投影位置 0，笔记的ID
            NotePad.Notes.COLUMN_NAME_NOTE,  // 投影位置 1，笔记的内容
            NotePad.Notes.COLUMN_NAME_TITLE, // 投影位置 2，笔记的标题
    };
    private static final int READ_NOTE_NOTE_INDEX = 1;
    private static final int READ_NOTE_TITLE_INDEX = 2;

    /*
     * UriMatcher 使用的常量，用于根据传入URI的模式选择相应的操作。
     * 新增了 CATEGORIES 和 CATEGORY_ID 用于处理分类表操作。
     * 新增了 TODOS 用于处理待办事项查询。
     */
    private static final int NOTES = 1;           // URI 匹配笔记集合
    private static final int NOTE_ID = 2;         // URI 匹配单条笔记（带ID）
    private static final int LIVE_FOLDER_NOTES = 3; // URI 匹配 Live Folder
    private static final int CATEGORIES = 4;      // 新增：URI 匹配分类集合
    private static final int CATEGORY_ID = 5;     // 新增：URI 匹配单个分类（带ID）
    private static final int TODOS = 6;           // 新增：URI 匹配待办事项集合

    /**
     * URI 匹配器，用于解析传入的URI并决定执行什么操作。
     */
    private static final UriMatcher sUriMatcher;

    // 数据库辅助类的实例句柄
    private DatabaseHelper mOpenHelper;

    /**
     * 静态初始化块：初始化静态对象，如 URI 匹配器和投影映射。
     * 这些代码在类加载时执行一次，用于初始化静态资源。
     */
    static {
        /*
         * 创建和初始化 URI 匹配器
         */
        sUriMatcher = new UriMatcher(UriMatcher.NO_MATCH);

        // 添加模式：以 "notes" 结尾的URI指向 NOTES 操作
        sUriMatcher.addURI(NotePad.AUTHORITY, "notes", NOTES);
        // 添加模式：以 "notes/#" (#代表数字ID) 结尾的URI指向 NOTE_ID 操作
        sUriMatcher.addURI(NotePad.AUTHORITY, "notes/#", NOTE_ID);
        // 添加模式：以 "live_folders/notes" 结尾的URI指向 LIVE_FOLDER_NOTES 操作
        sUriMatcher.addURI(NotePad.AUTHORITY, "live_folders/notes", LIVE_FOLDER_NOTES);
        // 新增：以 "categories" 结尾的URI指向 CATEGORIES 操作
        sUriMatcher.addURI(NotePad.AUTHORITY, "categories", CATEGORIES);
        // 新增：以 "categories/#" 结尾的URI指向 CATEGORY_ID 操作
        sUriMatcher.addURI(NotePad.AUTHORITY, "categories/#", CATEGORY_ID);
        // 新增：以 "todos" 结尾的URI指向 TODOS 操作
        sUriMatcher.addURI(NotePad.AUTHORITY, "todos", TODOS);

        /*
         * 创建和初始化返回所有列的投影映射
         */
        // 为笔记表创建投影映射
        sNotesProjectionMap = new HashMap<String, String>();
        sNotesProjectionMap.put(NotePad.Notes._ID, NotePad.Notes._ID);
        sNotesProjectionMap.put(NotePad.Notes.COLUMN_NAME_TITLE, NotePad.Notes.COLUMN_NAME_TITLE);
        sNotesProjectionMap.put(NotePad.Notes.COLUMN_NAME_NOTE, NotePad.Notes.COLUMN_NAME_NOTE);
        sNotesProjectionMap.put(NotePad.Notes.COLUMN_NAME_CREATE_DATE, NotePad.Notes.COLUMN_NAME_CREATE_DATE);
        sNotesProjectionMap.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE);
        // 映射 category_id 列
        sNotesProjectionMap.put(NotePad.Notes.COLUMN_NAME_CATEGORY_ID, NotePad.Notes.COLUMN_NAME_CATEGORY_ID);
        // 新增：映射待办相关列
        sNotesProjectionMap.put(NotePad.Notes.COLUMN_NAME_IS_TODO, NotePad.Notes.COLUMN_NAME_IS_TODO);
        sNotesProjectionMap.put(NotePad.Notes.COLUMN_NAME_TODO_STATUS, NotePad.Notes.COLUMN_NAME_TODO_STATUS);
        sNotesProjectionMap.put(NotePad.Notes.COLUMN_NAME_TODO_PRIORITY, NotePad.Notes.COLUMN_NAME_TODO_PRIORITY);
        sNotesProjectionMap.put(NotePad.Notes.COLUMN_NAME_TODO_DUE_DATE, NotePad.Notes.COLUMN_NAME_TODO_DUE_DATE);

        // 为分类表创建投影映射
        sCategoriesProjectionMap = new HashMap<String, String>();
        sCategoriesProjectionMap.put(NotePad.Categories._ID, NotePad.Categories._ID);
        sCategoriesProjectionMap.put(NotePad.Categories.COLUMN_NAME_CATEGORY_NAME, NotePad.Categories.COLUMN_NAME_CATEGORY_NAME);
        sCategoriesProjectionMap.put(NotePad.Categories.COLUMN_NAME_CREATE_DATE, NotePad.Categories.COLUMN_NAME_CREATE_DATE);

        // 为 Live Folders 功能创建投影映射
        sLiveFolderProjectionMap = new HashMap<String, String>();
        sLiveFolderProjectionMap.put(LiveFolders._ID, NotePad.Notes._ID + " AS " + LiveFolders._ID);
        sLiveFolderProjectionMap.put(LiveFolders.NAME, NotePad.Notes.COLUMN_NAME_TITLE + " AS " + LiveFolders.NAME);
    }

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

        /**
         * 演示当底层数据存储改变时提供器必须考虑的情况。
         * 修改：实现了真正的数据库升级迁移，而不是简单删除数据。
         * 修改：添加从v4到v5的升级逻辑，添加待办字段。
         */
        @Override
        public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
            Log.w(TAG, "正在将数据库从版本 " + oldVersion + " 升级到 " + newVersion);

            // 处理从旧版本升级到 v5 的情况
            if (oldVersion < 5) {
                // 如果旧版本小于4，先升级到v4
                if (oldVersion < 4) {
                    // 1. 备份旧表
                    db.execSQL("ALTER TABLE " + NotePad.Notes.TABLE_NAME + " RENAME TO notes_backup;");

                    // 2. 创建新表（调用 onCreate，这会创建分类表和新的笔记表）
                    onCreate(db);

                    // 3. 从备份表迁移数据
                    // 将所有旧笔记的 category_id 设为 1（默认分类），忽略旧的单字段分类数据
                    db.execSQL("INSERT INTO " + NotePad.Notes.TABLE_NAME + " ("
                            + NotePad.Notes._ID + ","
                            + NotePad.Notes.COLUMN_NAME_TITLE + ","
                            + NotePad.Notes.COLUMN_NAME_NOTE + ","
                            + NotePad.Notes.COLUMN_NAME_CREATE_DATE + ","
                            + NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE + ","
                            + NotePad.Notes.COLUMN_NAME_CATEGORY_ID + ","
                            + NotePad.Notes.COLUMN_NAME_IS_TODO + ","
                            + NotePad.Notes.COLUMN_NAME_TODO_STATUS + ","
                            + NotePad.Notes.COLUMN_NAME_TODO_PRIORITY + ","
                            + NotePad.Notes.COLUMN_NAME_TODO_DUE_DATE
                            + ") SELECT "
                            + "_id, title, note, created, modified, 1, 0, 0, 1, 0 " // 默认值：不是待办，未完成，中优先级，无截止日期
                            + "FROM notes_backup;");

                    // 4. 删除备份表
                    db.execSQL("DROP TABLE notes_backup;");

                    Log.w(TAG, "数据库从 v" + oldVersion + " 到 v4 的迁移完成。");
                    oldVersion = 4; // 现在已经是v4了
                }

                // 从v4升级到v5：添加待办字段
                if (oldVersion == 4) {
                    // 添加待办相关字段到notes表
                    db.execSQL("ALTER TABLE " + NotePad.Notes.TABLE_NAME + " ADD COLUMN "
                            + NotePad.Notes.COLUMN_NAME_IS_TODO + " INTEGER DEFAULT 0;");
                    db.execSQL("ALTER TABLE " + NotePad.Notes.TABLE_NAME + " ADD COLUMN "
                            + NotePad.Notes.COLUMN_NAME_TODO_STATUS + " INTEGER DEFAULT 0;");
                    db.execSQL("ALTER TABLE " + NotePad.Notes.TABLE_NAME + " ADD COLUMN "
                            + NotePad.Notes.COLUMN_NAME_TODO_PRIORITY + " INTEGER DEFAULT 1;");
                    db.execSQL("ALTER TABLE " + NotePad.Notes.TABLE_NAME + " ADD COLUMN "
                            + NotePad.Notes.COLUMN_NAME_TODO_DUE_DATE + " INTEGER DEFAULT 0;");

                    Log.w(TAG, "数据库从 v4 到 v5 的迁移完成，已添加待办字段。");
                }
            }
        }
    }

    /**
     * 初始化提供器，创建一个新的 DatabaseHelper。
     * onCreate() 会在 Android 创建提供器以响应客户端请求时自动调用。
     */
    @Override
    public boolean onCreate() {
        // 创建一个新的辅助对象。数据库本身直到有访问时才会打开，
        // 并且只有在不存在时才会被创建。
        mOpenHelper = new DatabaseHelper(getContext());
        return true;
    }

    /**
     * 客户端调用 ContentResolver.query() 时触发。
     * 查询数据库并返回包含结果的游标。
     * 修改：增加了对分类表和待办事项的查询支持。
     */
    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs,
                        String sortOrder) {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();

        // 根据 URI 匹配模式选择相应的表和投影映射
        switch (sUriMatcher.match(uri)) {
            case NOTES:
                qb.setTables(NotePad.Notes.TABLE_NAME);
                qb.setProjectionMap(sNotesProjectionMap);
                break;
            case NOTE_ID:
                qb.setTables(NotePad.Notes.TABLE_NAME);
                qb.setProjectionMap(sNotesProjectionMap);
                // 为单条笔记添加 ID 过滤条件
                qb.appendWhere(NotePad.Notes._ID + "=" + uri.getPathSegments().get(NotePad.Notes.NOTE_ID_PATH_POSITION));
                break;
            case LIVE_FOLDER_NOTES:
                qb.setTables(NotePad.Notes.TABLE_NAME);
                qb.setProjectionMap(sLiveFolderProjectionMap);
                break;
            case CATEGORIES:  // 处理分类集合查询
                qb.setTables(NotePad.Categories.TABLE_NAME);
                qb.setProjectionMap(sCategoriesProjectionMap);
                break;
            case CATEGORY_ID: // 处理单个分类查询
                qb.setTables(NotePad.Categories.TABLE_NAME);
                qb.setProjectionMap(sCategoriesProjectionMap);
                qb.appendWhere(NotePad.Categories._ID + "=" + uri.getPathSegments().get(NotePad.Categories.CATEGORY_ID_PATH_POSITION));
                break;
            case TODOS: // 新增：处理待办事项查询
                qb.setTables(NotePad.Notes.TABLE_NAME);
                qb.setProjectionMap(sNotesProjectionMap);
                // 只查询待办事项
                qb.appendWhere(NotePad.Notes.COLUMN_NAME_IS_TODO + "=1");
                break;
            default:
                throw new IllegalArgumentException("未知的URI " + uri);
        }

        // 确定排序方式
        String orderBy;
        if (TextUtils.isEmpty(sortOrder)) {
            // 未指定排序时使用默认排序
            if (sUriMatcher.match(uri) == CATEGORIES || sUriMatcher.match(uri) == CATEGORY_ID) {
                orderBy = NotePad.Categories.COLUMN_NAME_CATEGORY_NAME + " ASC"; // 分类默认按名称升序
            } else if (sUriMatcher.match(uri) == TODOS) {
                orderBy = NotePad.Notes.TODO_DEFAULT_SORT_ORDER; // 待办事项默认排序
            } else {
                orderBy = NotePad.Notes.DEFAULT_SORT_ORDER; // 笔记默认按修改时间降序
            }
        } else {
            orderBy = sortOrder;
        }

        // 以"读取"模式打开数据库
        SQLiteDatabase db = mOpenHelper.getReadableDatabase();

        // 执行查询
        Cursor c = qb.query(db, projection, selection, selectionArgs, null, null, orderBy);

        // 告诉游标要监听哪个URI的变化，以便数据源改变时知道更新
        c.setNotificationUri(getContext().getContentResolver(), uri);
        return c;
    }

    /**
     * 客户端调用 ContentResolver.getType() 时触发。
     * 返回给定URI对应的MIME数据类型。
     * 修改：增加了对分类表和待办事项MIME类型的支持。
     */
    @Override
    public String getType(Uri uri) {
        switch (sUriMatcher.match(uri)) {
            case NOTES:
            case LIVE_FOLDER_NOTES:
            case TODOS: // 待办事项也是笔记类型
                return NotePad.Notes.CONTENT_TYPE; // 笔记集合类型
            case NOTE_ID:
                return NotePad.Notes.CONTENT_ITEM_TYPE; // 单个笔记类型
            case CATEGORIES:  // 分类集合类型
                return NotePad.Categories.CONTENT_TYPE;
            case CATEGORY_ID: // 单个分类类型
                return NotePad.Categories.CONTENT_ITEM_TYPE;
            default:
                throw new IllegalArgumentException("未知的URI " + uri);
        }
    }

    /**
     * 此方法描述打开笔记URI作为数据流时支持的MIME类型。
     */
    static ClipDescription NOTE_STREAM_TYPES = new ClipDescription(null,
            new String[] { ClipDescription.MIMETYPE_TEXT_PLAIN });

    /**
     * 返回可用数据流的类型。
     */
    @Override
    public String[] getStreamTypes(Uri uri, String mimeTypeFilter) {
        switch (sUriMatcher.match(uri)) {
            case NOTES:
            case LIVE_FOLDER_NOTES:
            case CATEGORIES:   // 分类不支持数据流
            case CATEGORY_ID:
            case TODOS:        // 待办事项支持数据流
                return null;
            case NOTE_ID:
                return NOTE_STREAM_TYPES.filterMimeTypes(mimeTypeFilter); // 只支持纯文本
            default:
                throw new IllegalArgumentException("未知的URI " + uri);
        }
    }

    /**
     * 返回每种支持流类型的数据流。
     */
    @Override
    public AssetFileDescriptor openTypedAssetFile(Uri uri, String mimeTypeFilter, Bundle opts)
            throws FileNotFoundException {
        String[] mimeTypes = getStreamTypes(uri, mimeTypeFilter);

        if (mimeTypes != null) {
            Cursor c = query(uri, READ_NOTE_PROJECTION, null, null, null);

            if (c == null || !c.moveToFirst()) {
                if (c != null) c.close();
                throw new FileNotFoundException("无法查询 " + uri);
            }

            return new AssetFileDescriptor(
                    openPipeHelper(uri, mimeTypes[0], opts, c, this), 0,
                    AssetFileDescriptor.UNKNOWN_LENGTH);
        }

        return super.openTypedAssetFile(uri, mimeTypeFilter, opts);
    }

    /**
     * ContentProvider.PipeDataWriter 的实现，
     * 执行将游标中的数据转换为客户端可读数据流的实际工作。
     */
    @Override
    public void writeDataToPipe(ParcelFileDescriptor output, Uri uri, String mimeType,
                                Bundle opts, Cursor c) {
        FileOutputStream fout = new FileOutputStream(output.getFileDescriptor());
        PrintWriter pw = null;
        try {
            pw = new PrintWriter(new OutputStreamWriter(fout, "UTF-8"));
            pw.println(c.getString(READ_NOTE_TITLE_INDEX)); // 写入标题
            pw.println("");
            pw.println(c.getString(READ_NOTE_NOTE_INDEX));  // 写入内容
        } catch (UnsupportedEncodingException e) {
            Log.w(TAG, "编码错误", e);
        } finally {
            c.close();
            if (pw != null) pw.flush();
            try { fout.close(); } catch (IOException e) { }
        }
    }

    /**
     * 客户端调用 ContentResolver.insert() 时触发。
     * 向数据库插入新行。此方法为未包含在传入映射中的列设置默认值。
     * 如果行被插入，则通知监听器数据变更。
     * 修改：增加了对分类表的插入支持，并为笔记设置了默认分类和待办状态。
     */
    @Override
    public Uri insert(Uri uri, ContentValues initialValues) {
        SQLiteDatabase db = mOpenHelper.getWritableDatabase();
        long rowId;
        Uri returnUri;
        ContentValues values = (initialValues != null) ?
                new ContentValues(initialValues) : new ContentValues();

        switch (sUriMatcher.match(uri)) {
            case NOTES: // 插入新笔记
            case TODOS: // 插入待办事项（也走notes表）
                Long now = Long.valueOf(System.currentTimeMillis());

                // 设置未提供的字段的默认值
                if (!values.containsKey(NotePad.Notes.COLUMN_NAME_CREATE_DATE))
                    values.put(NotePad.Notes.COLUMN_NAME_CREATE_DATE, now);
                if (!values.containsKey(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE))
                    values.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, now);
                if (!values.containsKey(NotePad.Notes.COLUMN_NAME_TITLE)) {
                    Resources r = Resources.getSystem();
                    values.put(NotePad.Notes.COLUMN_NAME_TITLE, r.getString(android.R.string.untitled));
                }
                if (!values.containsKey(NotePad.Notes.COLUMN_NAME_NOTE))
                    values.put(NotePad.Notes.COLUMN_NAME_NOTE, "");
                if (!values.containsKey(NotePad.Notes.COLUMN_NAME_CATEGORY_ID))
                    values.put(NotePad.Notes.COLUMN_NAME_CATEGORY_ID, 1); // 默认分类ID

                // 待办相关字段默认值
                if (!values.containsKey(NotePad.Notes.COLUMN_NAME_IS_TODO)) {
                    // 根据URI判断是否是待办
                    values.put(NotePad.Notes.COLUMN_NAME_IS_TODO,
                            (sUriMatcher.match(uri) == TODOS) ? 1 : 0);
                }
                if (!values.containsKey(NotePad.Notes.COLUMN_NAME_TODO_STATUS))
                    values.put(NotePad.Notes.COLUMN_NAME_TODO_STATUS, NotePad.TODO_STATUS_NOT_STARTED);
                if (!values.containsKey(NotePad.Notes.COLUMN_NAME_TODO_PRIORITY))
                    values.put(NotePad.Notes.COLUMN_NAME_TODO_PRIORITY, NotePad.TODO_PRIORITY_MEDIUM);
                if (!values.containsKey(NotePad.Notes.COLUMN_NAME_TODO_DUE_DATE))
                    values.put(NotePad.Notes.COLUMN_NAME_TODO_DUE_DATE, 0); // 无截止日期

                rowId = db.insert(NotePad.Notes.TABLE_NAME, NotePad.Notes.COLUMN_NAME_NOTE, values);

                if (rowId > 0) {
                    returnUri = ContentUris.withAppendedId(NotePad.Notes.CONTENT_ID_URI_BASE, rowId);
                    getContext().getContentResolver().notifyChange(returnUri, null);
                    // 如果是待办，也通知待办URI的观察者
                    if (values.getAsInteger(NotePad.Notes.COLUMN_NAME_IS_TODO) == 1) {
                        getContext().getContentResolver().notifyChange(NotePad.Notes.TODO_URI, null);
                    }
                    return returnUri;
                }
                break;

            case CATEGORIES: // 插入新分类
                if (!values.containsKey(NotePad.Categories.COLUMN_NAME_CREATE_DATE))
                    values.put(NotePad.Categories.COLUMN_NAME_CREATE_DATE, System.currentTimeMillis());

                // 分类名称必须指定且唯一
                if (!values.containsKey(NotePad.Categories.COLUMN_NAME_CATEGORY_NAME))
                    throw new IllegalArgumentException("必须指定分类名称");

                rowId = db.insert(NotePad.Categories.TABLE_NAME, null, values);

                if (rowId > 0) {
                    returnUri = ContentUris.withAppendedId(NotePad.Categories.CONTENT_ID_URI_BASE, rowId);
                    getContext().getContentResolver().notifyChange(returnUri, null);
                    // 分类改变时也通知笔记URI的观察者（以便下拉列表更新）
                    getContext().getContentResolver().notifyChange(NotePad.Notes.CONTENT_URI, null);
                    return returnUri;
                }
                break;

            default:
                throw new IllegalArgumentException("未知的URI " + uri);
        }

        throw new SQLException("插入行到 " + uri + " 失败");
    }

    /**
     * 客户端调用 ContentResolver.delete() 时触发。
     * 从数据库删除记录。
     * 修改：增加了对分类表和待办事项的删除支持，包含安全检查。
     */
    @Override
    public int delete(Uri uri, String where, String[] whereArgs) {
        SQLiteDatabase db = mOpenHelper.getWritableDatabase();
        String finalWhere;
        int count;

        switch (sUriMatcher.match(uri)) {
            case NOTES:
            case TODOS: // 待办事项删除走相同逻辑
                count = db.delete(NotePad.Notes.TABLE_NAME, where, whereArgs);
                break;
            case NOTE_ID:
                finalWhere = NotePad.Notes._ID + "=" +
                        uri.getPathSegments().get(NotePad.Notes.NOTE_ID_PATH_POSITION);
                if (where != null) finalWhere = finalWhere + " AND " + where;
                count = db.delete(NotePad.Notes.TABLE_NAME, finalWhere, whereArgs);
                break;
            case CATEGORIES: // 删除分类（简化处理）
                count = db.delete(NotePad.Categories.TABLE_NAME, where, whereArgs);
                break;
            case CATEGORY_ID: // 删除单个分类（包含安全检查）
                String categoryId = uri.getPathSegments().get(NotePad.Categories.CATEGORY_ID_PATH_POSITION);

                // 检查是否有笔记正在使用这个分类
                Cursor noteCheck = db.query(NotePad.Notes.TABLE_NAME,
                        new String[] {NotePad.Notes._ID},
                        NotePad.Notes.COLUMN_NAME_CATEGORY_ID + " = ?",
                        new String[] {categoryId}, null, null, null);

                if (noteCheck != null && noteCheck.getCount() > 0) {
                    noteCheck.close();
                    throw new SQLException("无法删除分类：有笔记正在使用它");
                }
                if (noteCheck != null) noteCheck.close();

                // 禁止删除默认分类（ID = 1）
                if ("1".equals(categoryId))
                    throw new SQLException("无法删除默认分类");

                finalWhere = NotePad.Categories._ID + "=" + categoryId;
                if (where != null) finalWhere = finalWhere + " AND " + where;
                count = db.delete(NotePad.Categories.TABLE_NAME, finalWhere, whereArgs);
                break;
            default:
                throw new IllegalArgumentException("未知的URI " + uri);
        }

        // 通知数据变更
        getContext().getContentResolver().notifyChange(uri, null);

        // 如果分类改变，也通知笔记URI的观察者
        if (sUriMatcher.match(uri) == CATEGORIES || sUriMatcher.match(uri) == CATEGORY_ID)
            getContext().getContentResolver().notifyChange(NotePad.Notes.CONTENT_URI, null);

        // 如果删除的是笔记，检查是否有待办事项被删除，通知待办URI观察者
        if (sUriMatcher.match(uri) == NOTES || sUriMatcher.match(uri) == NOTE_ID ||
                sUriMatcher.match(uri) == TODOS) {
            getContext().getContentResolver().notifyChange(NotePad.Notes.TODO_URI, null);
        }

        return count;
    }

    /**
     * 客户端调用 ContentResolver.update() 时触发。
     * 更新数据库中的记录。
     * 修改：增加了对分类表和待办事项的更新支持。
     */
    @Override
    public int update(Uri uri, ContentValues values, String where, String[] whereArgs) {
        SQLiteDatabase db = mOpenHelper.getWritableDatabase();
        int count;
        String finalWhere;

        switch (sUriMatcher.match(uri)) {
            case NOTES:
            case TODOS: // 待办事项更新走相同逻辑
                // 自动更新修改时间
                if (!values.containsKey(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE))
                    values.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, System.currentTimeMillis());
                count = db.update(NotePad.Notes.TABLE_NAME, values, where, whereArgs);
                break;
            case NOTE_ID:
                String noteId = uri.getPathSegments().get(NotePad.Notes.NOTE_ID_PATH_POSITION);
                finalWhere = NotePad.Notes._ID + "=" + noteId;
                if (where != null) finalWhere = finalWhere + " AND " + where;

                if (!values.containsKey(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE))
                    values.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, System.currentTimeMillis());

                count = db.update(NotePad.Notes.TABLE_NAME, values, finalWhere, whereArgs);
                break;
            case CATEGORIES: // 更新分类集合
                count = db.update(NotePad.Categories.TABLE_NAME, values, where, whereArgs);
                break;
            case CATEGORY_ID: // 更新单个分类
                String categoryId = uri.getPathSegments().get(NotePad.Categories.CATEGORY_ID_PATH_POSITION);

                // 警告：重命名默认分类（ID=1）
                if ("1".equals(categoryId) && values.containsKey(NotePad.Categories.COLUMN_NAME_CATEGORY_NAME))
                    Log.w(TAG, "正在重命名默认分类 (ID=1)");

                finalWhere = NotePad.Categories._ID + "=" + categoryId;
                if (where != null) finalWhere = finalWhere + " AND " + where;
                count = db.update(NotePad.Categories.TABLE_NAME, values, finalWhere, whereArgs);
                break;
            default:
                throw new IllegalArgumentException("未知的URI " + uri);
        }

        // 通知数据变更
        getContext().getContentResolver().notifyChange(uri, null);

        // 如果分类改变，也通知笔记URI的观察者
        if (sUriMatcher.match(uri) == CATEGORIES || sUriMatcher.match(uri) == CATEGORY_ID)
            getContext().getContentResolver().notifyChange(NotePad.Notes.CONTENT_URI, null);

        // 如果更新的是笔记，检查是否是待办事项更新，通知待办URI观察者
        if (sUriMatcher.match(uri) == NOTES || sUriMatcher.match(uri) == NOTE_ID ||
                sUriMatcher.match(uri) == TODOS) {
            // 检查是否更新了待办相关字段
            boolean isTodoUpdate = values.containsKey(NotePad.Notes.COLUMN_NAME_IS_TODO) ||
                    values.containsKey(NotePad.Notes.COLUMN_NAME_TODO_STATUS) ||
                    values.containsKey(NotePad.Notes.COLUMN_NAME_TODO_PRIORITY) ||
                    values.containsKey(NotePad.Notes.COLUMN_NAME_TODO_DUE_DATE);

            if (isTodoUpdate) {
                getContext().getContentResolver().notifyChange(NotePad.Notes.TODO_URI, null);
            }
        }

        return count;
    }

    /**
     * 测试包可以调用此方法以获取 NotePadProvider 底层数据库的句柄，
     * 以便可以向数据库插入测试数据。
     */
    DatabaseHelper getOpenHelperForTest() {
        return mOpenHelper;
    }
}