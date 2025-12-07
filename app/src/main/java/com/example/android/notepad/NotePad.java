package com.example.android.notepad;

import android.net.Uri;
import android.provider.BaseColumns;

/**
 * 定义Note Pad内容提供器与其客户端之间的契约。
 * 契约定义了客户端访问提供器所需的信息，这些信息可以作为一个或多个数据表。
 * 契约是一个公共的、不可扩展的（final）类，包含定义列名和URI的常量。
 * 编写良好的客户端只依赖于契约中的常量。
 */
public final class NotePad {
    // 将常量提升为公共，以便内部类访问
    public static final String SCHEME = "content://";
    public static final String AUTHORITY = "com.google.provider.NotePad";

    // 待办事项相关常量
    public static final int TODO_STATUS_NOT_STARTED = 0;
    public static final int TODO_STATUS_COMPLETED = 1;

    public static final int TODO_PRIORITY_LOW = 0;
    public static final int TODO_PRIORITY_MEDIUM = 1;
    public static final int TODO_PRIORITY_HIGH = 2;

    public static final int TYPE_NOTE = 0;
    public static final int TYPE_TODO = 1;

    // 此类无法被实例化
    private NotePad() {
    }

    /**
     * Notes表的契约
     */
    public static final class Notes implements BaseColumns {

        // 此类无法被实例化
        private Notes() {}

        /**
         * 此提供器提供的表名
         */
        public static final String TABLE_NAME = "notes";

        /*
         * URI定义
         */

        /**
         * Notes URI的路径部分
         */
        private static final String PATH_NOTES = "/notes";

        /**
         * Note ID URI的路径部分
         */
        private static final String PATH_NOTE_ID = "/notes/";

        /**
         * 在Note ID URI的路径部分中，笔记ID段的相对位置（从0开始）
         */
        public static final int NOTE_ID_PATH_POSITION = 1;

        /**
         * Live Folder URI的路径部分
         */
        private static final String PATH_LIVE_FOLDER = "/live_folders/notes";

        /**
         * 待办事项URI的路径部分
         */
        private static final String PATH_TODOS = "/todos";

        /**
         * 此表的内容URI
         */
        public static final Uri CONTENT_URI =  Uri.parse(SCHEME + AUTHORITY + PATH_NOTES);

        /**
         * 单条笔记的内容URI基础。调用者必须在此Uri后附加数字笔记ID来检索笔记
         */
        public static final Uri CONTENT_ID_URI_BASE
                = Uri.parse(SCHEME + AUTHORITY + PATH_NOTE_ID);

        /**
         * 单条笔记（由其ID指定）的内容URI匹配模式。用于匹配传入的URI或构造Intent
         */
        public static final Uri CONTENT_ID_URI_PATTERN
                = Uri.parse(SCHEME + AUTHORITY + PATH_NOTE_ID + "/#");

        /**
         * Live Folders笔记列表的内容Uri模式
         */
        public static final Uri LIVE_FOLDER_URI
                = Uri.parse(SCHEME + AUTHORITY + PATH_LIVE_FOLDER);

        /**
         * 待办事项列表的内容URI
         */
        public static final Uri TODO_URI
                = Uri.parse(SCHEME + AUTHORITY + PATH_TODOS);

        /*
         * MIME类型定义
         */

        /**
         * 提供笔记目录的{@link #CONTENT_URI}的MIME类型
         */
        public static final String CONTENT_TYPE = "vnd.android.cursor.dir/vnd.google.note";

        /**
         * 单条笔记的{@link #CONTENT_URI}子目录的MIME类型
         */
        public static final String CONTENT_ITEM_TYPE = "vnd.android.cursor.item/vnd.google.note";

        /**
         * 此表的默认排序顺序
         */
        public static final String DEFAULT_SORT_ORDER = "modified DESC";

        /**
         * 待办事项默认排序顺序：先按截止日期，再按优先级
         */
        public static final String TODO_DEFAULT_SORT_ORDER =
                "todo_due_date ASC, todo_priority DESC, modified DESC";

        /*
         * 列定义
         */

        /**
         * 笔记标题的列名
         * <P>类型：TEXT</P>
         */
        public static final String COLUMN_NAME_TITLE = "title";

        /**
         * 笔记内容的列名
         * <P>类型：TEXT</P>
         */
        public static final String COLUMN_NAME_NOTE = "note";

        /**
         * 创建时间戳的列名
         * <P>类型：INTEGER（来自System.curentTimeMillis()的长整型）</P>
         */
        public static final String COLUMN_NAME_CREATE_DATE = "created";

        /**
         * 修改时间戳的列名
         * <P>类型：INTEGER（来自System.curentTimeMillis()的长整型）</P>
         */
        public static final String COLUMN_NAME_MODIFICATION_DATE = "modified";

        /**
         * 分类ID的列名 (外键，指向categories表的_ID)
         * <P>类型：INTEGER</P>
         */
        public static final String COLUMN_NAME_CATEGORY_ID = "category_id";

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
    }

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
}