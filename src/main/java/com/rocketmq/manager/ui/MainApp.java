package com.rocketmq.manager.ui;

import com.rocketmq.manager.model.ConnectionConfig;
import com.rocketmq.manager.service.RocketMQService;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Font;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

/**
 * RocketMQ Manager — UI Design System v2.0
 *
 * 设计系统：深青色 (Teal) 工业色板，三字体协奏，渐进式信息架构
 * 布局：248px 深色侧边栏 + 60px 白色顶栏 + 浅灰内容区
 * 原则：数据优先、状态语义化、操作可达性
 */
public class MainApp extends Application {

    private RocketMQService service = new RocketMQService();
    private Stage primaryStage;
    private String cssUrl; // Dialog 弹窗共享 CSS URL

    // ═══ 设计令牌 — Design Tokens ═══
    // 主色 · Teal
    private static final String T_50  = "#f0fdfa";
    private static final String T_100 = "#ccfbf1";
    private static final String T_200 = "#99f6e4";
    private static final String T_300 = "#5eead4";
    private static final String T_400 = "#2dd4bf";
    private static final String T_500 = "#0d9488";
    private static final String T_600 = "#0f766e";
    private static final String T_700 = "#115e59";
    private static final String T_800 = "#134e4a";

    // 语义色
    private static final String S_SUCCESS   = "#10b981";
    private static final String S_SUCCESS_BG = "#d1fae5";
    private static final String S_WARNING   = "#f59e0b";
    private static final String S_WARNING_BG = "#fef3c7";
    private static final String S_ERROR     = "#ef4444";
    private static final String S_ERROR_BG  = "#fee2e2";
    private static final String S_INFO      = "#0ea5e9";
    private static final String S_INFO_BG   = "#e0f2fe";

    // 中性色 · Slate
    private static final String N_50  = "#f8fafc";
    private static final String N_100 = "#f1f5f9";
    private static final String N_200 = "#e2e8f0";
    private static final String N_300 = "#cbd5e1";
    private static final String N_400 = "#94a3b8";
    private static final String N_500 = "#64748b";
    private static final String N_600 = "#475569";
    private static final String N_700 = "#334155";
    private static final String N_800 = "#1e293b";
    private static final String N_900 = "#0f172a";

    // 侧边栏
    private static final String SIDEBAR_BG = "#0b1120";
    private static final String SIDEBAR_HOVER = "rgba(255,255,255,0.06)";
    private static final String SIDEBAR_ACTIVE = "rgba(13,148,136,0.15)";
    private static final String SIDEBAR_TEXT = "#94a3b8";
    private static final String SIDEBAR_TEXT_ACTIVE = "#2dd4bf";
    private static final String SIDEBAR_GROUP = "#475569";

    // 字体
    private static final String FONT_DISPLAY = "'Space Grotesk','Helvetica Neue','Arial Unicode MS','PingFang SC',sans-serif";
    private static final String FONT_BODY    = "'Inter','Helvetica Neue','Arial Unicode MS','PingFang SC',sans-serif";
    private static final String FONT_MONO    = "'JetBrains Mono','SF Mono','Menlo','Consolas',monospace";

    // ═══ 图标 · SVG 矢量图标系统 ═══
    // 使用 SVG path 实现矢量图标，效果等同于 iconfont.cn 字体图标
    // 风格：Lucide/Feather 线条风格，24×24 viewBox，stroke-based
    // 后续可替换为 iconfont.cn TTF 字体文件（架构兼容）

    // 导航图标
    private static final String IC_DASHBOARD  = "M3 3v8h8V3zM13 3v8h8V3zM3 13v8h8v-8zM13 13v8h8v-8z";
    private static final String IC_SERVER     = "M3 4h18v6H3zM3 14h18v6H3z";
    private static final String IC_TOPIC      = "M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z";
    private static final String IC_CONSUMERS  = "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2M8 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM22 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75";
    private static final String IC_SEARCH     = "M10 18a8 8 0 1 0 0-16 8 8 0 0 0 0 16zM21 21l-4.35-4.35";
    private static final String IC_SETTINGS   = "M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8zM12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M4.93 19.07l1.41-1.41M17.66 6.34l1.41-1.41";

    // 操作图标
    private static final String IC_PLUS       = "M12 5v14M5 12h14";
    private static final String IC_MINUS      = "M5 12h14";
    private static final String IC_DOWNLOAD   = "M12 3v12M7 10l5 5 5-5M5 21h14";
    private static final String IC_UPLOAD     = "M12 21V9M7 14l5-5 5 5M5 3h14";
    private static final String IC_REFRESH    = "M23 4v6h-6M1 20v-6h6M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15";
    private static final String IC_MENU       = "M4 7h16M4 12h16M4 17h16";
    private static final String IC_CHEVRON_LEFT = "M15 18l-6-6 6-6";
    private static final String IC_CHEVRON_RIGHT = "M9 18l6-6-6-6";

    // 状态图标
    private static final String IC_CHECK      = "M20 6L9 17l-5-5";
    private static final String IC_X_CIRCLE   = "M10 18a8 8 0 1 0 0-16 8 8 0 0 0 0 16zM7.5 7.5l5 5M12.5 7.5l-5 5";

    // 品牌/功能图标
    private static final String IC_ROCKET     = "M4.5 16.5c-1.5 1.26-2 5-2 5s3.74-.5 5-2c.71-.84.7-2.13-.09-2.91a2.18 2.18 0 0 0-2.91 0zM12 15l-3-3a22 22 0 0 1 2-3.95A12.88 12.88 0 0 1 22 2c0 2.72-.78 7.5-6 11a22.35 22.35 0 0 1-4 2zM9 12H4s.55-3.03 2-4c1.62-1.08 5 0 5 0zM12 15v5s3.03-.55 4-2c1.08-1.62 0-5 0-5";
    private static final String IC_POWER      = "M12 4v8M7.5 7a7 7 0 1 0 9 0";
    private static final String IC_SEND       = "M22 2L11 13M22 2l-7 20-4-9-9-4 20-7z";

    /**
     * 创建 SVG 矢量图标节点
     * @param pathData  SVG path d 属性 (24×24 viewBox)
     * @param size      目标尺寸 (px)
     * @param colorHex  描边颜色 (#RRGGBB)
     * @return StackPane 包裹的图标节点，可直接用作 Node
     */
    private static StackPane svgIcon(String pathData, double size, String colorHex) {
        SVGPath path = new SVGPath();
        path.setContent(pathData);
        path.setFill(Color.TRANSPARENT);
        path.setStroke(Color.web(colorHex));
        path.setStrokeWidth(2.0);
        path.setStrokeLineCap(StrokeLineCap.ROUND);
        path.setStrokeLineJoin(StrokeLineJoin.ROUND);
        path.getStyleClass().add("svg-icon");
        double scale = size / 24.0;
        path.setScaleX(scale);
        path.setScaleY(scale);
        StackPane wrapper = new StackPane(path);
        wrapper.setPrefSize(size, size);
        wrapper.setMinSize(size, size);
        wrapper.setMaxSize(size, size);
        return wrapper;
    }

    /** 状态标签辅助：成功 */
    private void statusOk(Label label, String msg) {
        label.setGraphic(svgIcon(IC_CHECK, 14, S_SUCCESS));
        label.setText(msg);
        label.getStyleClass().setAll("status-ok");
    }
    /** 状态标签辅助：错误 */
    private void statusErr(Label label, String msg) {
        label.setGraphic(svgIcon(IC_X_CIRCLE, 14, S_ERROR));
        label.setText(msg);
        label.getStyleClass().setAll("status-err");
    }
    /** 状态标签辅助：等待中 */
    private void statusWait(Label label, String msg) {
        label.setGraphic(svgIcon(IC_REFRESH, 14, S_WARNING));
        label.setText(msg);
        label.getStyleClass().setAll("status-wait");
    }

    // 连接页
    private ListView<String> favoritesList = new ListView<>();
    private TextField connNameField = new TextField();
    private TextField connNamesrvField = new TextField();
    private TextField accessKeyField = new TextField();
    private PasswordField secretKeyField = new PasswordField();
    private CheckBox authCheckBox = new CheckBox("认证");
    private CheckBox tlsCheckBox = new CheckBox("TLS");
    private CheckBox nsConfigCheckBox = new CheckBox("NameServer Config");
    private Label connStatusLabel = new Label();
    private Button connectBtn = new Button("连接");

    // 主界面
    private BorderPane mainLayout;
    private VBox connectionPage, contentPage;
    private VBox sidebarRef;
    private boolean sidebarCollapsed = false;
    private final java.util.List<Label> sidebarNavLabels = new java.util.ArrayList<>();
    private final java.util.List<Label> sidebarGroupLabels = new java.util.ArrayList<>();
    private VBox sidebarBrandText;
    private ToggleButton navDashboardBtn, navBrokerBtn, navTopicBtn, navConsumerBtn, navTraceBtn;
    private ListView<String> leftList = new ListView<>();
    private Label leftListTitle = new Label();
    private TabPane detailTabs = new TabPane();
    private Label bottomStatusBar = new Label();
    private ObservableList<String> favorites = FXCollections.observableArrayList();
    private VBox kvConfigPanelRef;
    private HBox connThreeLayout;

    // 底部过滤复选框 — 仅对 Topic 视图有效（SYSTEM/RETRY/DLQ 是 Topic 的分类标签）
    private CheckBox filterSystem = new CheckBox("SYSTEM");
    private CheckBox filterRetry = new CheckBox("RETRY");
    private CheckBox filterDlq = new CheckBox("DLQ");

    // KV 配置值字段引用
    private Map<String, TextField> kvValueFields = new HashMap<>();

    // Tab 搜索过滤 — 保存原始数据用于搜索过滤
    private Map<String, List<Map<String,Object>>> tabOriginalData = new HashMap<>();

    // 所有 topic 原始列表
    private List<String> allTopics = new ArrayList<>();
    private String currentSelectedItem = "";
    private String currentView = "";

    // 驾驶舱刷新定时器
    private Timeline dashboardTimeline;
    // 驾驶舱指标卡引用（用于5秒刷新更新）
    private VBox dashboardBrokerCard, dashboardTopicCard, dashboardConsumerCard, dashboardTpsCard;
    // Broker 数据缓存（用于列表 CellFactory 查找 brokerId/brokerRole）
    private List<Map<String,Object>> brokerDataCache = new ArrayList<>();
    // Topic 总消息数缓存（用于列表 CellFactory 显示 TotalMessage）
    private Map<String, Long> topicTotalMessages = new HashMap<>();

    // 连接下拉选择器（替代原来固定的 Label）
    private ComboBox<String> connSelector = new ComboBox<>();

    // 完整连接配置存储 — key: "name (ns)" → ConnectionConfig
    private Map<String, ConnectionConfig> connectionConfigs = new LinkedHashMap<>();

    @FunctionalInterface interface Task { void run() throws Exception; }

    // ═══ CSS 设计系统 v3.0 —— 紧凑专业风格 ═══
    private static final String CSS = String.join("\n",
        // ─── 基础 ────────────────────────────
        ".root { -fx-font-family: 'Inter','Helvetica Neue','Arial Unicode MS','PingFang SC',sans-serif; -fx-font-size: 13px; -fx-background-color: #f8fafc; }",

        // ─── 侧边栏 ──────────────────────────
        ".sidebar { -fx-background-color: #0b1120; -fx-pref-width: 220px; -fx-padding: 16px 10px; -fx-spacing: 2px; }",
        ".sidebar-collapsed { -fx-pref-width: 64px; -fx-padding: 16px 6px; }",
        ".sidebar-brand { -fx-alignment: CENTER_LEFT; -fx-padding: 0 10px 12px 10px; }",
        ".sidebar-collapsed .sidebar-brand { -fx-padding: 0 4px 12px 4px; -fx-alignment: CENTER; }",
        ".sidebar-brand-icon { -fx-pref-width: 30px; -fx-pref-height: 30px; -fx-background-radius: 8; }",
        ".sidebar-brand-name { -fx-font-family: 'Space Grotesk','Helvetica Neue','Arial Unicode MS','PingFang SC',sans-serif; -fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #f8fafc; }",
        ".sidebar-brand-sub { -fx-font-size: 10px; -fx-text-fill: #64748b; }",
        ".sidebar-group-label { -fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #475569; -fx-padding: 12px 10px 4px 10px; -fx-letter-spacing: 0.08em; }",
        ".sidebar-divider { -fx-background-color: rgba(255,255,255,0.06); -fx-pref-height: 1px; -fx-padding: 0; }",

        // ─── 导航项 ──────────────────────────
        ".nav-item { -fx-background-color: transparent; -fx-text-fill: #94a3b8; -fx-font-size: 12px; -fx-font-weight: 500; -fx-alignment: CENTER_LEFT; -fx-padding: 8px 10px; -fx-background-radius: 6; -fx-cursor: hand; -fx-border-width: 0; -fx-pref-width: 200px; }",
        ".nav-item-collapsed { -fx-pref-width: 52px; -fx-max-width: 52px; -fx-min-width: 52px; -fx-padding: 8px; -fx-alignment: CENTER; }",
        ".nav-item:hover { -fx-background-color: rgba(255,255,255,0.06); -fx-text-fill: #e2e8f0; }",
        ".nav-item:hover .svg-icon { -fx-stroke: #e2e8f0; }",
        ".nav-item:selected { -fx-background-color: rgba(37,99,235,0.15); -fx-text-fill: #60a5fa; }",
        ".nav-item:selected .svg-icon { -fx-stroke: #60a5fa; }",
        ".nav-item-icon { -fx-font-size: 14px; -fx-pref-width: 22px; -fx-text-alignment: CENTER; }",

        // ─── 顶栏 ────────────────────────────
        ".topbar { -fx-background-color: #0b1120; -fx-pref-height: 48px; -fx-border-color: #1e293b; -fx-border-width: 0 0 1 0; -fx-alignment: CENTER_LEFT; -fx-padding: 0 16px; -fx-spacing: 10px; }",
        ".topbar-search { -fx-background-color: #1e293b; -fx-text-fill: #e2e8f0; -fx-border-color: #334155; -fx-border-width: 1; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 0 10px; -fx-font-size: 12px; -fx-pref-height: 32px; -fx-pref-width: 240px; }",
        ".topbar-search:focused { -fx-background-color: #0f172a; -fx-border-color: #3b82f6; -fx-effect: dropshadow(gaussian, rgba(37,99,235,0.12), 4, 0, 0, 0); }",
        ".conn-selector { -fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-size: 12px; -fx-font-weight: 500; -fx-padding: 0px 10px; -fx-background-radius: 100; -fx-border-width: 0; -fx-pref-height: 28px; -fx-min-width: 180px; }",
        ".conn-selector .list-cell { -fx-text-fill: #334155; -fx-font-size: 12px; }",
        ".conn-selector .list-cell:focused { -fx-background-color: transparent; -fx-text-fill: #334155; }",
        ".btn-disconnect { -fx-background-color: transparent; -fx-text-fill: #e2e8f0; -fx-cursor: hand; -fx-border-color: #475569; -fx-border-radius: 6; -fx-border-width: 1; -fx-padding: 5px 12px; -fx-font-size: 12px; }",
        ".btn-disconnect:hover { -fx-background-color: rgba(255,255,255,0.08); -fx-text-fill: #ffffff; }",
        ".btn-ghost-top { -fx-background-color: transparent; -fx-text-fill: #e2e8f0; -fx-cursor: hand; -fx-background-radius: 6; -fx-border-color: #475569; -fx-border-width: 1; -fx-border-radius: 6; -fx-padding: 5px 12px; -fx-font-size: 12px; }",
        ".btn-ghost-top:hover { -fx-background-color: rgba(255,255,255,0.08); -fx-text-fill: #ffffff; }",

        // ─── 列表面板 ────────────────────────
        ".list-panel { -fx-background-color: #ffffff; -fx-border-color: #e2e8f0; -fx-border-width: 0 1 0 0; -fx-pref-width: 260px; }",
        ".panel-header { -fx-text-fill: #0f172a; -fx-font-family: 'Space Grotesk','Helvetica Neue','Arial Unicode MS','PingFang SC',sans-serif; -fx-font-size: 14px; -fx-font-weight: bold; -fx-padding: 12px 12px 8px 12px; }",
        ".fav-list, .left-list { -fx-background-color: transparent; -fx-cell-size: 30px; -fx-font-size: 12px; }",
        ".fav-list .list-cell, .left-list .list-cell { -fx-background-color: transparent; -fx-text-fill: #334155; -fx-padding: 4px 10px; -fx-cursor: hand; }",
        ".fav-list .list-cell:hover, .left-list .list-cell:hover { -fx-background-color: #f1f5f9; -fx-text-fill: #0f172a; }",
        ".fav-list .list-cell:selected, .left-list .list-cell:selected { -fx-background-color: #2563eb; -fx-text-fill: #ffffff; -fx-font-weight: bold; }",
        ".fav-list .list-cell:selected:hover, .left-list .list-cell:selected:hover { -fx-background-color: #1d4ed8; -fx-text-fill: #ffffff; -fx-font-weight: bold; }",
        ".fav-list .list-cell:focused, .left-list .list-cell:focused { -fx-background-color: transparent; -fx-text-fill: #334155; }",
        ".fav-list .list-cell:selected:focused, .left-list .list-cell:selected:focused { -fx-background-color: #1d4ed8; -fx-text-fill: #ffffff; -fx-font-weight: bold; }",

        // ─── 输入框 ──────────────────────────
        ".text-input { -fx-background-color: #ffffff; -fx-text-fill: #334155; -fx-border-color: #d1d5db; -fx-border-width: 1; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 0 10px; -fx-font-size: 13px; -fx-pref-height: 32px; }",
        ".text-input:focused { -fx-border-color: #2563eb; -fx-effect: dropshadow(gaussian, rgba(37,99,235,0.08), 4, 0, 0, 0); }",
        ".text-input:disabled { -fx-background-color: #f8fafc; -fx-text-fill: #cbd5e1; }",
        ".search-input { -fx-background-color: #f8fafc; -fx-text-fill: #334155; -fx-border-color: transparent; -fx-border-width: 1; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 0 10px; -fx-font-size: 12px; -fx-pref-height: 30px; }",
        ".search-input:focused { -fx-background-color: #ffffff; -fx-border-color: #2563eb; }",
        ".form-label { -fx-text-fill: #475569; -fx-font-size: 12px; -fx-pref-width: 80px; -fx-alignment: CENTER_LEFT; -fx-font-weight: 500; }",

        // ─── 按钮 ────────────────────────────
        ".btn-primary { -fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: 500; -fx-background-radius: 6; -fx-border-width: 0; -fx-padding: 0 12px; -fx-cursor: hand; -fx-pref-height: 32px; -fx-font-size: 13px; }",
        ".btn-primary:hover { -fx-background-color: #1d4ed8; }",
        ".btn-primary:disabled { -fx-background-color: #93c5fd; }",
        ".btn-secondary { -fx-background-color: #ffffff; -fx-text-fill: #475569; -fx-border-color: #d1d5db; -fx-border-width: 1; -fx-background-radius: 6; -fx-padding: 0 12px; -fx-cursor: hand; -fx-pref-height: 32px; -fx-font-size: 13px; }",
        ".btn-secondary:hover { -fx-border-color: #9ca3af; -fx-background-color: #f9fafb; }",
        ".btn-ghost { -fx-background-color: transparent; -fx-text-fill: #475569; -fx-cursor: hand; -fx-background-radius: 6; -fx-padding: 5px 12px; -fx-font-size: 12px; -fx-border-width: 0; }",
        ".btn-ghost:hover { -fx-background-color: #f1f5f9; }",
        ".btn-danger { -fx-background-color: #ffffff; -fx-text-fill: #ef4444; -fx-border-color: #fee2e2; -fx-border-width: 1; -fx-background-radius: 6; -fx-padding: 0 12px; -fx-cursor: hand; -fx-pref-height: 32px; -fx-font-size: 13px; }",
        ".btn-danger:hover { -fx-background-color: #fee2e2; }",
        ".btn-icon { -fx-background-color: transparent; -fx-text-fill: #64748b; -fx-cursor: hand; -fx-background-radius: 6; -fx-border-color: #e2e8f0; -fx-border-width: 1; -fx-border-radius: 6; -fx-min-width: 30px; -fx-min-height: 30px; -fx-font-size: 14px; }",
        ".btn-icon:hover { -fx-background-color: #f1f5f9; }",
        ".btn-icon-dark { -fx-background-color: transparent; -fx-text-fill: #94a3b8; -fx-cursor: hand; -fx-background-radius: 6; -fx-border-color: rgba(255,255,255,0.15); -fx-border-width: 1; -fx-border-radius: 6; -fx-min-width: 30px; -fx-min-height: 30px; -fx-font-size: 14px; }",
        ".btn-icon-dark:hover { -fx-background-color: rgba(255,255,255,0.08); -fx-text-fill: #e2e8f0; }",
        ".btn-tool { -fx-background-color: #ffffff; -fx-text-fill: #475569; -fx-cursor: hand; -fx-background-radius: 6; -fx-border-color: #d1d5db; -fx-border-width: 1; -fx-border-radius: 6; -fx-min-width: 30px; -fx-min-height: 26px; -fx-font-size: 12px; -fx-padding: 0 8px; }",
        ".btn-tool:hover { -fx-background-color: #f9fafb; }",
        ".btn-sm { -fx-pref-height: 28px; -fx-padding: 0 10px; -fx-font-size: 12px; -fx-background-radius: 6; }",

        // ─── 复选框（轻盈风格）─────────────────
        ".check-box { -fx-text-fill: #475569; -fx-font-size: 12px; }",
        ".check-box .box { -fx-border-color: #d1d5db; -fx-border-width: 1; -fx-border-radius: 4; -fx-background-radius: 4; -fx-background-color: #ffffff; -fx-pref-width: 14px; -fx-pref-height: 14px; -fx-padding: 2px; }",
        ".check-box:hover .box { -fx-border-color: #3b82f6; -fx-background-color: #eff6ff; }",
        ".check-box:selected .box { -fx-background-color: #2563eb; -fx-border-color: #2563eb; }",
        ".check-box:selected .mark { -fx-background-color: #ffffff; -fx-pref-width: 8px; -fx-pref-height: 8px; }",
        ".check-box:selected { -fx-text-fill: #1d4ed8; }",
        ".check-filter { -fx-text-fill: #64748b; -fx-font-size: 11px; }",
        ".check-filter .box { -fx-border-color: #d1d5db; -fx-border-width: 1; -fx-border-radius: 3; -fx-pref-width: 14px; -fx-pref-height: 14px; }",
        ".check-filter:hover .box { -fx-border-color: #3b82f6; -fx-background-color: #eff6ff; }",
        ".check-filter:selected .box { -fx-background-color: #2563eb; -fx-border-color: #2563eb; }",
        ".check-filter:selected .mark { -fx-background-color: #ffffff; }",
        ".check-filter:selected { -fx-text-fill: #1d4ed8; }",

        // ─── Tab（顶部横排）────────────────────
        ".detail-tabs { -fx-background-color: #ffffff; }",
        ".detail-tabs .tab-header-area { -fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-width: 0 0 1 0; }",
        ".detail-tabs .tab-header-background { -fx-background-color: transparent; }",
        ".detail-tabs .tab { -fx-background-color: transparent; -fx-padding: 8px 14px; -fx-cursor: hand; }",
        ".detail-tabs .tab-label { -fx-text-fill: #475569; -fx-font-size: 12px; }",
        ".detail-tabs .tab:selected .tab-label { -fx-text-fill: #2563eb; -fx-font-weight: bold; }",
        ".detail-tabs .tab:hover { -fx-background-color: #f1f5f9; }",

        // ─── 表格 ────────────────────────────
        ".table-view { -fx-background-color: #ffffff; -fx-border-color: #e2e8f0; -fx-table-cell-border-color: #e2e8f0; }",
        ".table-view .column-header { -fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-width: 0 1 1 0; -fx-pref-height: 30px; }",
        ".table-view .column-header .label { -fx-text-fill: #475569; -fx-font-size: 11px; -fx-font-weight: bold; -fx-alignment: CENTER-LEFT; -fx-padding: 0 10px; }",
        ".table-view .table-row-cell { -fx-cell-size: 28px; -fx-text-fill: #334155; -fx-font-size: 12px; }",
        ".table-view .table-row-cell:odd { -fx-background-color: #f8fafc; }",
        ".table-view .table-row-cell:hover { -fx-background-color: #f1f5f9; }",
        ".table-view .table-row-cell:hover .table-cell { -fx-text-fill: #0f172a; }",
        ".table-view .table-row-cell:selected { -fx-background-color: #2563eb; -fx-text-fill: #ffffff; }",
        ".table-view .table-row-cell:selected .table-cell { -fx-text-fill: #ffffff; -fx-font-weight: bold; }",
        ".table-view .table-row-cell:selected .table-cell:focused { -fx-text-fill: #ffffff; -fx-font-weight: bold; }",
        ".table-view .table-row-cell:selected:hover { -fx-background-color: #1d4ed8; -fx-text-fill: #ffffff; }",
        ".table-view .table-row-cell:selected:hover .table-cell { -fx-text-fill: #ffffff; -fx-font-weight: bold; }",
        ".table-view .table-row-cell:focused { -fx-background-color: transparent; }",
        ".table-view .table-row-cell:focused .table-cell { -fx-text-fill: inherit; }",
        ".table-view .table-row-cell:selected:focused { -fx-background-color: #1d4ed8; -fx-text-fill: #ffffff; }",
        ".table-view .table-row-cell:selected:focused .table-cell { -fx-text-fill: #ffffff; -fx-font-weight: bold; }",
        ".table-view .table-cell:focused { -fx-background-color: transparent; -fx-text-fill: inherit; }",
        ".table-view .table-cell { -fx-padding: 0 10px; -fx-alignment: CENTER-LEFT; -fx-border-color: #e2e8f0; -fx-border-width: 0 1 0 0; }",
        ".table-view .placeholder .label { -fx-text-fill: #94a3b8; -fx-font-size: 12px; }",

        // ─── 指标卡 ──────────────────────────
        ".metric-card { -fx-background-color: #ffffff; -fx-border-color: #e2e8f0; -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 16px; -fx-cursor: hand; }",
        ".metric-card:hover { -fx-border-color: #3b82f6; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.04), 6, 0, 0, 2); }",
        ".metric-label { -fx-text-fill: #64748b; -fx-font-size: 11px; -fx-font-weight: 600; -fx-letter-spacing: 0.04em; }",
        ".metric-value { -fx-text-fill: #0f172a; -fx-font-family: 'Space Grotesk','Helvetica Neue','Arial Unicode MS','PingFang SC',sans-serif; -fx-font-size: 28px; -fx-font-weight: bold; }",
        ".metric-trend { -fx-text-fill: #10b981; -fx-font-size: 11px; -fx-font-family: 'JetBrains Mono','SF Mono',monospace; }",
        ".metric-trend-warn { -fx-text-fill: #f59e0b; -fx-font-size: 11px; -fx-font-family: 'JetBrains Mono','SF Mono',monospace; }",

        // ─── 状态徽章 ────────────────────────
        ".badge { -fx-font-size: 11px; -fx-font-weight: 600; -fx-padding: 2px 6px; -fx-background-radius: 100; }",
        ".badge-success { -fx-background-color: #d1fae5; -fx-text-fill: #047857; }",
        ".badge-warning { -fx-background-color: #fef3c7; -fx-text-fill: #b45309; }",
        ".badge-error { -fx-background-color: #fee2e2; -fx-text-fill: #b91c1c; }",
        ".badge-info { -fx-background-color: #e0f2fe; -fx-text-fill: #0369a1; }",
        ".badge-neutral { -fx-background-color: #f1f5f9; -fx-text-fill: #475569; }",

        // ─── KV 配置行 ───────────────────────
        ".kv-row { -fx-border-color: #f1f5f9; -fx-border-width: 0 0 1 0; -fx-pref-height: 30px; -fx-alignment: CENTER_LEFT; }",
        ".kv-row:hover { -fx-background-color: #eff6ff; }",
        ".kv-key { -fx-text-fill: #334155; -fx-font-size: 12px; -fx-padding: 0 10px; -fx-font-family: 'JetBrains Mono','SF Mono',monospace; }",
        ".kv-val { -fx-text-fill: #2563eb; -fx-font-size: 12px; -fx-alignment: CENTER_RIGHT; -fx-padding: 0 10px; -fx-font-family: 'JetBrains Mono','SF Mono',monospace; }",

        // ─── 工具栏 ──────────────────────────
        ".detail-toolbar { -fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-width: 0 0 1 0; -fx-padding: 8px 12px; -fx-alignment: CENTER_LEFT; -fx-spacing: 6px; }",

        // ─── 消息 ────────────────────────────
        ".msg-list { -fx-background-color: #ffffff; -fx-cell-size: 30px; -fx-font-size: 12px; }",
        ".msg-list .list-cell { -fx-background-color: transparent; -fx-text-fill: #475569; -fx-padding: 4px 10px; -fx-cursor: hand; -fx-font-family: 'JetBrains Mono','SF Mono',monospace; }",
        ".msg-list .list-cell:hover { -fx-background-color: #f1f5f9; -fx-text-fill: #0f172a; }",
        ".msg-list .list-cell:selected { -fx-background-color: #2563eb; -fx-text-fill: #ffffff; -fx-font-weight: bold; }",
        ".msg-list .list-cell:selected:hover { -fx-background-color: #1d4ed8; -fx-text-fill: #ffffff; -fx-font-weight: bold; }",
        ".msg-list .list-cell:focused { -fx-background-color: transparent; -fx-text-fill: #475569; }",
        ".msg-list .list-cell:selected:focused { -fx-background-color: #1d4ed8; -fx-text-fill: #ffffff; -fx-font-weight: bold; }",
        ".radio-btn { -fx-text-fill: #475569; -fx-font-size: 12px; }",
        ".radio-btn .radio { -fx-border-color: #d1d5db; -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8; -fx-background-color: #ffffff; -fx-pref-width: 14px; -fx-pref-height: 14px; -fx-padding: 2px; }",
        ".radio-btn:hover .radio { -fx-border-color: #3b82f6; -fx-background-color: #eff6ff; }",
        ".radio-btn:selected .radio { -fx-background-color: #2563eb; -fx-border-color: #2563eb; }",
        ".radio-btn:selected .dot { -fx-background-color: #ffffff; -fx-pref-width: 5px; -fx-pref-height: 5px; }",
        ".radio-btn:selected { -fx-text-fill: #1d4ed8; }",
        ".combo-box { -fx-font-size: 12px; -fx-background-color: #ffffff; -fx-border-color: #d1d5db; -fx-border-radius: 6; -fx-background-radius: 6; -fx-pref-height: 26px; }",

        // ─── 状态文本 ────────────────────────
        ".status-ok { -fx-text-fill: #10b981; }",
        ".status-err { -fx-text-fill: #ef4444; }",
        ".status-wait { -fx-text-fill: #f59e0b; }",

        // ─── 状态栏 ──────────────────────────
        ".status-bar { -fx-background-color: #f8fafc; -fx-text-fill: #64748b; -fx-padding: 6px 12px; -fx-font-size: 11px; -fx-pref-height: 28px; -fx-border-color: #e2e8f0; -fx-border-width: 1 0 0 0; -fx-alignment: CENTER_LEFT; }",
        ".meta-bar { -fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-width: 1 0 0 0; -fx-padding: 6px 12px; -fx-alignment: CENTER_LEFT; -fx-spacing: 12px; }",
        ".meta-label { -fx-text-fill: #64748b; -fx-font-size: 11px; -fx-font-family: 'JetBrains Mono','SF Mono',monospace; }",

        // ─── 代码区 ──────────────────────────
        ".code-area { -fx-control-inner-background: #0f172a; -fx-text-fill: #cdd6f4; -fx-font-family: 'JetBrains Mono','SF Mono','Menlo',monospace; -fx-font-size: 12px; }",

        // ─── 滚动条 ──────────────────────────
        ".scroll-bar:vertical { -fx-background-color: transparent; -fx-pref-width: 8px; }",
        ".scroll-bar:vertical .thumb { -fx-background-color: #cbd5e1; -fx-background-radius: 4; }",
        ".scroll-bar:vertical .thumb:hover { -fx-background-color: #94a3b8; }",
        ".scroll-bar:vertical .track { -fx-background-color: transparent; }",
        ".scroll-bar:vertical .increment-button, .scroll-bar:vertical .decrement-button { -fx-pref-height: 0; -fx-opacity: 0; }",

        // ─── Dialog 弹窗 ────────────────────
        ".dialog-pane { -fx-font-family: 'Inter','Helvetica Neue','Arial Unicode MS','PingFang SC',sans-serif; -fx-background-color: #ffffff; }",
        ".dialog-pane .header-panel { -fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-width: 0 0 1 0; -fx-padding: 8px 12px; }",
        ".dialog-pane .header-panel .label { -fx-font-family: 'Inter','Helvetica Neue','Arial Unicode MS','PingFang SC',sans-serif; -fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #0f172a; }",
        ".dialog-pane .content { -fx-font-family: 'Inter','Helvetica Neue','Arial Unicode MS','PingFang SC',sans-serif; -fx-font-size: 12px; -fx-padding: 8px 12px; }",
        ".dialog-pane .content .label { -fx-font-family: 'Inter','Helvetica Neue','Arial Unicode MS','PingFang SC',sans-serif; -fx-font-size: 12px; -fx-text-fill: #334155; }",
        ".dialog-pane .button-bar { -fx-padding: 6px 12px 10px 12px; }",
        ".dialog-pane .button-bar .button { -fx-font-family: 'Inter','Helvetica Neue','Arial Unicode MS','PingFang SC',sans-serif; -fx-font-size: 12px; -fx-font-weight: 500; -fx-background-radius: 6; -fx-padding: 6px 12px; -fx-pref-height: 30px; -fx-min-height: 28px; }",
        ".dialog-pane .button-bar .button:default { -fx-background-color: #2563eb; -fx-text-fill: white; }",
        ".dialog-pane .button-bar .button:default:hover { -fx-background-color: #1d4ed8; }",
        ".dialog-pane .button-bar .button:not(:default) { -fx-background-color: #ffffff; -fx-text-fill: #475569; -fx-border-color: #d1d5db; -fx-border-width: 1; }",
        ".dialog-pane .button-bar .button:not(:default):hover { -fx-background-color: #f9fafb; -fx-border-color: #9ca3af; }"
    );

    // ═══ 启动 ═══
    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        stage.setTitle("RocketMQ Manager");
        // 设置应用图标：小火箭 logo，多尺寸适配 dock / 任务栏 / 标题栏
        try {
            InputStream icon16 = getClass().getResourceAsStream("/icons/rocket-icon-16.png");
            InputStream icon32 = getClass().getResourceAsStream("/icons/rocket-icon-32.png");
            InputStream icon64 = getClass().getResourceAsStream("/icons/rocket-icon-64.png");
            InputStream icon128 = getClass().getResourceAsStream("/icons/rocket-icon-128.png");
            InputStream icon256 = getClass().getResourceAsStream("/icons/rocket-icon-256.png");
            InputStream icon512 = getClass().getResourceAsStream("/icons/rocket-icon-512.png");
            if (icon256 != null) stage.getIcons().add(new Image(icon256));
            if (icon512 != null) stage.getIcons().add(new Image(icon512));
            if (icon128 != null) stage.getIcons().add(new Image(icon128));
            if (icon64 != null) stage.getIcons().add(new Image(icon64));
            if (icon32 != null) stage.getIcons().add(new Image(icon32));
            if (icon16 != null) stage.getIcons().add(new Image(icon16));
        } catch (Exception e) {
            e.printStackTrace();
        }
        stage.setWidth(1440); stage.setHeight(900);
        stage.setMinWidth(1100); stage.setMinHeight(700);
        stage.setX(50); stage.setY(50);

        buildConnectionPage();
        buildContentPage();
        mainLayout = new BorderPane();
        showConnectionPage();

        Scene scene = new Scene(mainLayout);
        // JavaFX 8 不支持 data: URL，需要写入临时文件再加载
        try {
            java.io.File cssFile = java.io.File.createTempFile("rocketmq-manager", ".css");
            cssFile.deleteOnExit();
            java.nio.file.Files.write(cssFile.toPath(), CSS.getBytes("UTF-8"));
            cssUrl = cssFile.toURI().toURL().toString();
            scene.getStylesheets().add(cssUrl);
        } catch (Exception e) {
            e.printStackTrace();
        }
        stage.setScene(scene);
        stage.show();
        stage.toFront(); stage.requestFocus();

        loadFavorites();
        favoritesList.setItems(favorites);
        resetFormToDefault();

        // 预热：如果有已保存的连接，提前在后台启动 admin，避免连接时等待 15 秒
        if (!connectionConfigs.isEmpty()) {
            ConnectionConfig firstCfg = connectionConfigs.values().iterator().next();
            service.preWarm(firstCfg);
        }
    }

    private void showConnectionPage() { mainLayout.setCenter(connectionPage); }
    private void showContentPage() { mainLayout.setCenter(contentPage); }

    // ════════════════════════════════════════════════════════════════
    // 连接页面
    // ════════════════════════════════════════════════════════════════

    private void buildConnectionPage() {
        connectionPage = new VBox();

        // 品牌顶栏
        HBox topBar = new HBox(12);
        topBar.setStyle("-fx-background-color: " + SIDEBAR_BG + "; -fx-pref-height: 60px; -fx-padding: 0 24px; -fx-alignment: CENTER_LEFT;");
        StackPane brandIcon = svgIcon(IC_ROCKET, 28, T_300);
        Label brandText = new Label("RocketMQ Manager");
        brandText.setStyle("-fx-font-family: " + FONT_DISPLAY + "; -fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #f8fafc;");
        Label brandSub = new Label("Console");
        brandSub.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b; -fx-padding: 4 0 0 8;");
        topBar.getChildren().addAll(brandIcon, brandText, brandSub);
        connectionPage.getChildren().add(topBar);

        // 三栏布局
        connThreeLayout = new HBox();
        connThreeLayout.setStyle("-fx-background-color: " + N_50 + ";");
        HBox.setHgrow(connThreeLayout, Priority.ALWAYS); VBox.setVgrow(connThreeLayout, Priority.ALWAYS);

        VBox left = buildFavoritesPanel(); left.setPrefWidth(260); left.setMinWidth(220);
        VBox center = buildConnectionForm();
        kvConfigPanelRef = buildKvConfigPanel(); kvConfigPanelRef.setPrefWidth(340); kvConfigPanelRef.setMinWidth(280);
        kvConfigPanelRef.setVisible(false); kvConfigPanelRef.setManaged(false);

        connThreeLayout.getChildren().addAll(left, center, kvConfigPanelRef);
        connectionPage.getChildren().add(connThreeLayout);
        VBox.setVgrow(connThreeLayout, Priority.ALWAYS);
    }

    private VBox buildFavoritesPanel() {
        VBox p = new VBox();
        p.setStyle("-fx-background-color: #ffffff; -fx-border-color: " + N_200 + "; -fx-border-width: 0 1 0 0;");
        p.getChildren().add(new Label("收藏夹") {{ getStyleClass().add("panel-header"); }});

        favoritesList.getStyleClass().add("fav-list");
        favoritesList.getSelectionModel().selectedItemProperty().addListener((o, ov, v) -> {
            if (v != null) {
                String[] ps = v.split("\\(");
                if (ps.length >= 2) {
                    connNameField.setText(ps[0].trim());
                    connNamesrvField.setText(ps[1].replace(")", "").trim());
                    // 恢复完整配置（auth/TLS/KV config）
                    ConnectionConfig cfg = connectionConfigs.get(v);
                    if (cfg != null) {
                        authCheckBox.setSelected(cfg.isAuthEnabled());
                        accessKeyField.setText(cfg.getAccessKey() != null ? cfg.getAccessKey() : "");
                        secretKeyField.setText(cfg.getSecretKey() != null ? cfg.getSecretKey() : "");
                        tlsCheckBox.setSelected(cfg.isUseTLS());
                        nsConfigCheckBox.setSelected(cfg.isNsConfigEnabled());
                        // 恢复 KV 配置值
                        if (cfg.getKvConfig() != null) {
                            for (Map.Entry<String, String> e : cfg.getKvConfig().entrySet()) {
                                TextField f = kvValueFields.get(e.getKey());
                                if (f != null) f.setText(e.getValue());
                            }
                        }
                        updateKvConfigAddr(ps[1].replace(")", "").trim());
                    }
                    // 预热选中连接 — 用户点击连接时可直接复用
                    if (cfg != null) {
                        service.preWarm(cfg);
                    }
                }
            }
        });
        VBox.setVgrow(favoritesList, Priority.ALWAYS);
        p.getChildren().add(favoritesList);

        HBox btns = new HBox(6); btns.setPadding(new Insets(12)); btns.setAlignment(Pos.CENTER);

        Button addBtn = new Button(); addBtn.setGraphic(svgIcon(IC_PLUS, 16, N_600)); addBtn.getStyleClass().add("btn-icon");
        addBtn.setTooltip(new Tooltip("增加"));
        addBtn.setOnAction(e -> {
            String name = connNameField.getText().trim();
            String ns = connNamesrvField.getText().trim();
            if (name.isEmpty() || ns.isEmpty()) { connStatusLabel.setText("请填写名称和 NameServer"); connStatusLabel.getStyleClass().setAll("status-err"); return; }
            String entry = name + " (" + ns + ")";
            if (!favorites.contains(entry)) {
                favorites.add(entry);
                saveConnectionConfig(entry);
                saveFavorites();
                statusOk(connStatusLabel, "已添加");
            }
        });

        Button delBtn = new Button(); delBtn.setGraphic(svgIcon(IC_MINUS, 16, N_600)); delBtn.getStyleClass().add("btn-icon");
        delBtn.setTooltip(new Tooltip("删除"));
        delBtn.setOnAction(e -> {
            String sel = favoritesList.getSelectionModel().getSelectedItem();
            if (sel == null) { connStatusLabel.setText("请先选择一个连接"); return; }
            Alert dlg = new Alert(Alert.AlertType.CONFIRMATION, "确认删除\"" + sel + "\"？");
            dlg.setHeaderText("删除收藏");
            java.util.Optional<ButtonType> r = dlg.showAndWait();
            if (r.get() == ButtonType.OK) { favorites.remove(sel); connectionConfigs.remove(sel); saveFavorites(); statusOk(connStatusLabel, "已删除"); }
        });

        Button importBtn = new Button(); importBtn.setGraphic(svgIcon(IC_DOWNLOAD, 16, N_600)); importBtn.getStyleClass().add("btn-icon");
        importBtn.setTooltip(new Tooltip("导入"));
        importBtn.setOnAction(e -> {
            javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
            fc.setTitle("导入连接配置");
            fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("JSON 文件", "*.json"));
            java.io.File f = fc.showOpenDialog(primaryStage);
            if (f == null) return;
            try {
                String json = new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8");
                java.util.List<com.alibaba.fastjson.JSONObject> list = com.alibaba.fastjson.JSON.parseArray(json, com.alibaba.fastjson.JSONObject.class);
                int count = 0;
                for (com.alibaba.fastjson.JSONObject o : list) {
                    String name = o.getString("name");
                    String ns = o.getString("nameServer");
                    if (name != null && ns != null) {
                        String entry = name + " (" + ns + ")";
                        if (!favorites.contains(entry)) {
                            favorites.add(entry);
                            // 恢复完整配置
                            ConnectionConfig cfg = new ConnectionConfig(name, ns);
                            cfg.setAuthEnabled(o.getBooleanValue("authEnabled"));
                            cfg.setAccessKey(o.getString("accessKey"));
                            cfg.setSecretKey(o.getString("secretKey"));
                            cfg.setUseTLS(o.getBooleanValue("useTLS"));
                            cfg.setNsConfigEnabled(o.getBooleanValue("nsConfigEnabled"));
                            com.alibaba.fastjson.JSONObject kv = o.getJSONObject("kvConfig");
                            if (kv != null) {
                                Map<String, String> kvMap = new LinkedHashMap<>();
                                for (String k : kv.keySet()) kvMap.put(k, kv.getString(k));
                                cfg.setKvConfig(kvMap);
                            }
                            connectionConfigs.put(entry, cfg);
                            count++;
                        }
                    }
                }
                saveFavorites(); // 持久化导入的连接
                statusOk(connStatusLabel, "导入 " + count + " 个连接");
            } catch (Exception ex) { statusErr(connStatusLabel, ex.getMessage()); }
        });

        Button exportBtn = new Button(); exportBtn.setGraphic(svgIcon(IC_UPLOAD, 16, N_600)); exportBtn.getStyleClass().add("btn-icon");
        exportBtn.setTooltip(new Tooltip("导出"));
        exportBtn.setOnAction(e -> {
            if (favorites.isEmpty()) { connStatusLabel.setText("收藏夹为空"); return; }
            javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
            fc.setTitle("导出连接配置");
            fc.setInitialFileName("rocketmq-connections.json");
            fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("JSON 文件", "*.json"));
            java.io.File f = fc.showSaveDialog(primaryStage);
            if (f == null) return;
            try {
                java.util.List<java.util.Map<String,Object>> list = new java.util.ArrayList<>();
                for (String fav : favorites) {
                    ConnectionConfig cfg = connectionConfigs.get(fav);
                    java.util.Map<String,Object> m = new java.util.LinkedHashMap<>();
                    if (cfg != null) {
                        m.put("name", cfg.getName());
                        m.put("nameServer", cfg.getNameServer());
                        m.put("authEnabled", cfg.isAuthEnabled());
                        m.put("accessKey", cfg.getAccessKey());
                        m.put("secretKey", cfg.getSecretKey());
                        m.put("useTLS", cfg.isUseTLS());
                        m.put("nsConfigEnabled", cfg.isNsConfigEnabled());
                        m.put("kvConfig", cfg.getKvConfig());
                    } else {
                        String[] ps = fav.split("\\(");
                        if (ps.length >= 2) { m.put("name", ps[0].trim()); m.put("nameServer", ps[1].replace(")","").trim()); }
                    }
                    list.add(m);
                }
                java.nio.file.Files.write(f.toPath(), com.alibaba.fastjson.JSON.toJSONString(list, true).getBytes("UTF-8"));
                statusOk(connStatusLabel, "已导出 " + list.size() + " 个连接");
            } catch (Exception ex) { statusErr(connStatusLabel, ex.getMessage()); }
        });

        btns.getChildren().addAll(addBtn, delBtn, importBtn, exportBtn);
        p.getChildren().add(btns);
        return p;
    }

    private VBox buildConnectionForm() {
        VBox p = new VBox(12); p.setPadding(new Insets(24, 32, 24, 32));
        p.setStyle("-fx-background-color: " + N_50 + ";"); HBox.setHgrow(p, Priority.ALWAYS);

        // 标题
        StackPane logoIcon = svgIcon(IC_ROCKET, 24, T_600);
        Label t = new Label("连接配置");
        t.setStyle("-fx-font-family: " + FONT_DISPLAY + "; -fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: " + T_700 + ";");
        p.getChildren().add(new HBox(10, logoIcon, t));

        // 表单字段
        p.getChildren().add(formField("名称", connNameField)); connNameField.getStyleClass().add("text-input"); connNameField.setPrefWidth(320);
        p.getChildren().add(formField("NameServer", connNamesrvField)); connNamesrvField.getStyleClass().add("text-input"); connNamesrvField.setPrefWidth(320);

        // 复选框行
        HBox chk = new HBox(16, authCheckBox, tlsCheckBox, nsConfigCheckBox); chk.setPadding(new Insets(2,0,2,0));
        authCheckBox.getStyleClass().add("check-box"); tlsCheckBox.getStyleClass().add("check-box"); nsConfigCheckBox.getStyleClass().add("check-box");
        nsConfigCheckBox.selectedProperty().addListener((o,ov,v) -> { kvConfigPanelRef.setVisible(v); kvConfigPanelRef.setManaged(v); });
        p.getChildren().add(chk);

        // 认证字段
        p.getChildren().add(formField("AccessKey", accessKeyField)); accessKeyField.getStyleClass().add("text-input"); accessKeyField.setPrefWidth(320); accessKeyField.setDisable(true);
        p.getChildren().add(formField("SecretKey", secretKeyField)); secretKeyField.getStyleClass().add("text-input"); secretKeyField.setPrefWidth(320); secretKeyField.setDisable(true);
        authCheckBox.selectedProperty().addListener((o,ov,v) -> { accessKeyField.setDisable(!v); secretKeyField.setDisable(!v); });

        // 按钮行
        HBox br = new HBox(12);
        connectBtn.getStyleClass().add("btn-primary"); connectBtn.setOnAction(e -> doConnect());
        Button flush = new Button("清空"); flush.getStyleClass().add("btn-secondary");
        flush.setOnAction(e -> resetFormToDefault());
        br.getChildren().addAll(connectBtn, flush, connStatusLabel); br.setPadding(new Insets(8,0,0,0));
        connStatusLabel.setStyle("-fx-text-fill: " + N_400 + "; -fx-font-size: 12px;");
        p.getChildren().add(br);

        p.getChildren().add(new Region() {{ VBox.setVgrow(this, Priority.ALWAYS); }});
        return p;
    }

    private VBox buildKvConfigPanel() {
        VBox p = new VBox();
        p.setStyle("-fx-background-color: #ffffff; -fx-border-color: " + N_200 + "; -fx-border-width: 0 0 0 1;");
        p.getChildren().add(new Label("NameServer 配置项") {{ getStyleClass().add("panel-header"); }});

        String[][] cfgs = {
            {"defaultThreadPoolNums","16"},{"defaultThreadPoolQueueCapacity","100000"},
            {"serverSocketBacklog","1024"},{"clusterName","DefaultCluster"},
            {"brokerName","broker-a"},{"brokerId","0"},{"brokerRole","ASYNC_MASTER"},
            {"namesrvAddr","172.18.107.231:9876"},{"brokerIP1","172.18.107.231"},
            {"listenPort","10911"},{"autoCreateTopicEnable","true"},
            {"autoCreateSubscriptionGroup","true"},{"deleteTopicWithBrokerRegistration","false"}
        };
        VBox kvList = new VBox();
        kvValueFields.clear();
        for (String[] kv : cfgs) {
            HBox row = new HBox(); row.getStyleClass().add("kv-row");
            Label k = new Label(kv[0]); k.getStyleClass().add("kv-key"); k.setPrefWidth(180);
            TextField v = new TextField(kv[1]);
            v.setStyle("-fx-background-color: transparent; -fx-text-fill: " + T_500 + "; -fx-border-color: transparent; -fx-font-size: 12px; -fx-alignment: CENTER_RIGHT; -fx-font-family: 'JetBrains Mono','SF Mono',monospace;");
            v.focusedProperty().addListener((o,ov,focused) -> v.setStyle(focused
                ? "-fx-background-color: #ffffff; -fx-text-fill: " + T_500 + "; -fx-border-color: " + T_500 + "; -fx-border-radius: 4; -fx-font-size: 12px; -fx-font-family: 'JetBrains Mono','SF Mono',monospace;"
                : "-fx-background-color: transparent; -fx-text-fill: " + T_500 + "; -fx-border-color: transparent; -fx-font-size: 12px; -fx-alignment: CENTER_RIGHT; -fx-font-family: 'JetBrains Mono','SF Mono',monospace;"));
            HBox.setHgrow(v, Priority.ALWAYS);
            row.getChildren().addAll(k, v); kvList.getChildren().add(row);
            kvValueFields.put(kv[0], v);
        }
        ScrollPane scroll = new ScrollPane(kvList);
        scroll.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");
        scroll.setFitToWidth(true); scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS); p.getChildren().add(scroll);
        return p;
    }

    private void updateKvConfigAddr(String addr) {
        TextField v = kvValueFields.get("namesrvAddr");
        if (v != null) v.setText(addr);
    }

    // ════════════════════════════════════════════════════════════════
    // 主内容页面
    // ════════════════════════════════════════════════════════════════

    private void buildContentPage() {
        contentPage = new VBox();

        // ─── 顶栏 ───────────────────────────
        HBox topbar = new HBox(12); topbar.getStyleClass().add("topbar");

        // 连接下拉选择器 — 支持切换连接
        connSelector.getStyleClass().add("conn-selector");
        connSelector.setPromptText("选择连接...");
        connSelector.setOnAction(e -> {
            String sel = connSelector.getValue();
            if (sel != null && !sel.isEmpty()) {
                // 切换到选中的连接
                String ns = sel.contains("(") ? sel.replaceAll(".*\\((.*?)\\).*","$1") : sel;
                doSwitchConnection(sel.split(" \\(")[0], ns);
            }
        });

        // 断开按钮 — 紧接在连接选择器后面
        Button disc = new Button("断开"); disc.setGraphic(svgIcon(IC_POWER, 14, "#e2e8f0"));
        disc.setContentDisplay(javafx.scene.control.ContentDisplay.LEFT);
        disc.getStyleClass().add("btn-disconnect");
        disc.setOnAction(e -> doDisconnect());

        Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);

        // 连接管理按钮 — 右侧，点击回到连接页面
        Button connMgmt = new Button("连接管理"); connMgmt.setGraphic(svgIcon(IC_SETTINGS, 14, "#e2e8f0"));
        connMgmt.setContentDisplay(javafx.scene.control.ContentDisplay.LEFT);
        connMgmt.getStyleClass().add("btn-ghost-top");
        connMgmt.setOnAction(e -> doDisconnect());

        topbar.getChildren().addAll(connSelector, disc, spacer, connMgmt);
        contentPage.getChildren().add(topbar);

        // ─── 主体：侧边栏 + 内容 ────────────
        HBox body = new HBox(); VBox.setVgrow(body, Priority.ALWAYS);

        // 侧边栏
        sidebarRef = buildSidebar();

        // 中间列表栏
        VBox listPanel = new VBox(); listPanel.getStyleClass().add("list-panel");
        // 标题行：标题 + 弹簧 + 刷新按钮
        HBox titleRow = new HBox(); titleRow.getStyleClass().add("panel-header");
        titleRow.setAlignment(Pos.CENTER_LEFT);
        leftListTitle.setStyle("-fx-text-fill: #0f172a; -fx-font-family: 'Space Grotesk','Helvetica Neue',sans-serif; -fx-font-size: 14px; -fx-font-weight: bold;");
        Region titleSpring = new Region(); HBox.setHgrow(titleSpring, Priority.ALWAYS);
        Button ref = new Button(); ref.setGraphic(svgIcon(IC_REFRESH, 14, N_500));
        ref.setStyle("-fx-background-color: transparent; -fx-border-color: transparent; -fx-cursor: hand; -fx-padding: 4px;");
        ref.setOnAction(e -> refreshCurrentView());
        titleRow.getChildren().addAll(leftListTitle, titleSpring, ref);
        listPanel.getChildren().add(titleRow);

        // 搜索框 — 输入关键字自动过滤列表
        TextField search = new TextField(); search.setPromptText("输入关键字过滤..."); search.getStyleClass().add("search-input");
        HBox sw = new HBox(search); sw.setPadding(new Insets(0,10,6,10)); HBox.setHgrow(search, Priority.ALWAYS);
        listPanel.getChildren().add(sw);

        // 搜索框实时过滤逻辑
        search.textProperty().addListener((o, ov, kw) -> applyListFilter(kw));

        leftList.getStyleClass().add("left-list");
        leftList.getSelectionModel().selectedItemProperty().addListener((o,ov,v) -> { if (v != null) { currentSelectedItem = v; onLeftListSelect(v); } });
        VBox.setVgrow(leftList, Priority.ALWAYS); listPanel.getChildren().add(leftList);

        // Topic 分类过滤器（仅 Topic 视图可见）
        HBox filterRow = new HBox(10); filterRow.setAlignment(Pos.CENTER_LEFT);
        filterRow.setPadding(new Insets(6,10,6,10));
        filterSystem.getStyleClass().add("check-filter"); filterSystem.setSelected(true);
        filterRetry.getStyleClass().add("check-filter"); filterRetry.setSelected(true);
        filterDlq.getStyleClass().add("check-filter"); filterDlq.setSelected(true);
        filterSystem.selectedProperty().addListener((o,ov,v) -> applyTopicFilter());
        filterRetry.selectedProperty().addListener((o,ov,v) -> applyTopicFilter());
        filterDlq.selectedProperty().addListener((o,ov,v) -> applyTopicFilter());
        filterRow.getChildren().addAll(filterSystem, filterRetry, filterDlq);
        listPanel.getChildren().add(filterRow);

        // 右侧详情
        VBox detailPanel = new VBox(); detailPanel.setStyle("-fx-background-color: " + N_50 + ";"); HBox.setHgrow(detailPanel, Priority.ALWAYS);
        detailTabs.getStyleClass().add("detail-tabs");
        detailTabs.setTabClosingPolicy(javafx.scene.control.TabPane.TabClosingPolicy.UNAVAILABLE);
        detailTabs.getSelectionModel().selectedItemProperty().addListener((o,ov,tab) -> { if (tab != null && !currentSelectedItem.isEmpty()) onTabSelect(tab); });
        VBox.setVgrow(detailTabs, Priority.ALWAYS); detailPanel.getChildren().add(detailTabs);

        // 状态栏
        HBox statusBar = new HBox(16); statusBar.getStyleClass().add("status-bar");
        statusBar.getChildren().addAll(bottomStatusBar);
        statusBar.setPrefHeight(28);
        detailPanel.getChildren().add(statusBar);

        // 初始状态：过滤器不可见（连接后默认进驾驶舱）
        setTopicFiltersVisible(false);

        // 固定侧边栏宽度（由 buildSidebar 根据折叠状态维护）
        HBox.setHgrow(sidebarRef, Priority.NEVER);

        // 列表面板 — 允许拖动调整宽度（最小 320 保证刷新按钮+勾选框完整显示）
        double savedListW = loadListPanelWidth();
        listPanel.setPrefWidth(savedListW);
        listPanel.setMinWidth(320);
        HBox.setHgrow(listPanel, Priority.NEVER);

        // 可拖动分隔条 — 鼠标拖拽调整列表面板宽度
        Region dragDivider = new Region();
        dragDivider.setPrefWidth(5);
        dragDivider.setStyle("-fx-background-color: " + N_200 + "; -fx-cursor: h-resize;");
        dragDivider.setMinWidth(5); dragDivider.setMaxWidth(5);
        HBox.setHgrow(dragDivider, Priority.NEVER);
        final double[] dragStart = new double[2];
        dragDivider.setOnMousePressed(e -> { dragStart[0] = e.getScreenX(); dragStart[1] = listPanel.getWidth(); dragDivider.setStyle("-fx-background-color: " + T_400 + "; -fx-cursor: h-resize;"); });
        dragDivider.setOnMouseDragged(e -> {
            double delta = e.getScreenX() - dragStart[0];
            double newW = dragStart[1] + delta;
            if (newW >= 320 && newW <= 600) {
                listPanel.setPrefWidth(newW);
            }
        });
        dragDivider.setOnMouseReleased(e -> { saveListPanelWidth(listPanel.getWidth()); dragDivider.setStyle("-fx-background-color: " + N_200 + "; -fx-cursor: h-resize;"); });
        dragDivider.setOnMouseEntered(e -> { if (!dragDivider.getStyle().contains(T_400)) dragDivider.setStyle("-fx-background-color: " + N_300 + "; -fx-cursor: h-resize;"); });
        dragDivider.setOnMouseExited(e -> { if (!dragDivider.getStyle().contains(T_400)) dragDivider.setStyle("-fx-background-color: " + N_200 + "; -fx-cursor: h-resize;"); });

        body.getChildren().addAll(sidebarRef, listPanel, dragDivider, detailPanel);
        contentPage.getChildren().add(body);

        // 保存列表面板和分隔条引用
        this.listPanelRef = listPanel;
        this.dragDividerRef = dragDivider;
    }

    /** 列表面板引用 — 驾驶舱时需要隐藏 */
    private VBox listPanelRef;
    /** 可拖动分隔条引用 — 跟随列表面板一起隐藏/显示 */
    private Region dragDividerRef;

    /** 统一控制列表面板和拖动分隔条的显隐 */
    private void setListPanelVisible(boolean visible) {
        if (listPanelRef != null) { listPanelRef.setVisible(visible); listPanelRef.setManaged(visible); }
        if (dragDividerRef != null) { dragDividerRef.setVisible(visible); dragDividerRef.setManaged(visible); }
    }

    /** 构建侧边栏 — 深色背景，分组导航（可折叠为图标模式）
     * 监控概览: 驾驶舱 / Broker列表
     * 资源管理: 主题管理 / 消费者组 / 消息轨迹
     * brand 下方显示当前连接信息
     */
    private VBox buildSidebar() {
        VBox sb = new VBox(); sb.getStyleClass().add("sidebar");
        sb.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE); sb.setMaxWidth(javafx.scene.layout.Region.USE_PREF_SIZE);

        // 品牌区
        HBox brand = new HBox(12); brand.getStyleClass().add("sidebar-brand");
        StackPane brandIcon = new StackPane();
        brandIcon.setStyle("-fx-background-color: linear-gradient(to bottom right, #0d9488, #115e59); -fx-pref-width: 36px; -fx-pref-height: 36px; -fx-background-radius: 10;");
        brandIcon.getChildren().add(svgIcon(IC_ROCKET, 20, "#ffffff"));
        sidebarBrandText = new VBox();
        Label bn = new Label("RocketMQ"); bn.getStyleClass().add("sidebar-brand-name");
        Label bs = new Label("Manager Console"); bs.getStyleClass().add("sidebar-brand-sub");
        sidebarBrandText.getChildren().addAll(bn, bs);
        brand.getChildren().addAll(brandIcon, sidebarBrandText);
        sb.getChildren().add(brand);

        // 分隔线
        Region divider = new Region();
        divider.setStyle("-fx-background-color: rgba(255,255,255,0.06); -fx-pref-height: 1px;");
        sb.getChildren().add(divider);

        // 分组: 监控概览
        Label g1 = new Label("监控概览") {{ getStyleClass().add("sidebar-group-label"); }};
        sidebarGroupLabels.add(g1);
        sb.getChildren().add(g1);
        navDashboardBtn = navItem(svgIcon(IC_DASHBOARD, 18, SIDEBAR_TEXT), "驾驶舱");
        navBrokerBtn = navItem(svgIcon(IC_SERVER, 18, SIDEBAR_TEXT), "Broker 列表");
        navDashboardBtn.setOnAction(e -> showDashboard());
        navBrokerBtn.setOnAction(e -> showBrokers());
        sb.getChildren().addAll(navDashboardBtn, navBrokerBtn);

        // 分组: 资源管理
        Label g2 = new Label("资源管理") {{ getStyleClass().add("sidebar-group-label"); }};
        sidebarGroupLabels.add(g2);
        sb.getChildren().add(g2);
        navTopicBtn = navItem(svgIcon(IC_TOPIC, 18, SIDEBAR_TEXT), "主题管理");
        navConsumerBtn = navItem(svgIcon(IC_CONSUMERS, 18, SIDEBAR_TEXT), "消费者组");
        navTraceBtn = navItem(svgIcon(IC_SEARCH, 18, SIDEBAR_TEXT), "消息轨迹");
        navTopicBtn.setOnAction(e -> showTopics());
        navConsumerBtn.setOnAction(e -> showConsumers());
        navTraceBtn.setOnAction(e -> showTrace());
        sb.getChildren().addAll(navTopicBtn, navConsumerBtn, navTraceBtn);

        // 弹性空间
        sb.getChildren().add(new Region() {{ VBox.setVgrow(this, Priority.ALWAYS); }});

        // 折叠/展开按钮
        Button toggle = new Button();
        toggle.setGraphic(svgIcon(IC_CHEVRON_LEFT, 16, SIDEBAR_TEXT));
        toggle.getStyleClass().add("btn-icon-dark");
        toggle.setTooltip(new Tooltip("折叠导航栏"));
        toggle.setOnAction(e -> toggleSidebar(sb, toggle));
        HBox toggleWrap = new HBox(toggle); toggleWrap.setAlignment(Pos.CENTER); toggleWrap.setPadding(new Insets(8,0,0,0));
        sb.getChildren().add(toggleWrap);

        return sb;
    }

    /** 切换侧边栏折叠/展开 */
    private void toggleSidebar(VBox sb, Button toggle) {
        sidebarCollapsed = !sidebarCollapsed;
        if (sidebarCollapsed) {
            sb.getStyleClass().add("sidebar-collapsed");
        } else {
            sb.getStyleClass().remove("sidebar-collapsed");
        }
        sidebarBrandText.setVisible(!sidebarCollapsed);
        sidebarBrandText.setManaged(!sidebarCollapsed);
        for (Label g : sidebarGroupLabels) { g.setVisible(!sidebarCollapsed); g.setManaged(!sidebarCollapsed); }
        for (Label l : sidebarNavLabels) { l.setVisible(!sidebarCollapsed); l.setManaged(!sidebarCollapsed); }
        for (javafx.scene.Node n : sb.getChildren()) {
            if (n instanceof ToggleButton) {
                if (sidebarCollapsed) n.getStyleClass().add("nav-item-collapsed");
                else n.getStyleClass().remove("nav-item-collapsed");
            }
        }
        toggle.setGraphic(svgIcon(sidebarCollapsed ? IC_CHEVRON_RIGHT : IC_CHEVRON_LEFT, 16, SIDEBAR_TEXT));
        toggle.setTooltip(new Tooltip(sidebarCollapsed ? "展开导航栏" : "折叠导航栏"));
    }

    /** 侧边栏导航项创建 */
    private ToggleButton navItem(javafx.scene.Node icon, String label) {
        HBox content = new HBox(10); content.setAlignment(Pos.CENTER_LEFT);
        Label tx = new Label(label); tx.setStyle("-fx-text-fill: " + SIDEBAR_TEXT + "; -fx-font-size: 13px; -fx-font-weight: 500;");
        sidebarNavLabels.add(tx);
        content.getChildren().addAll(icon, tx);

        ToggleButton btn = new ToggleButton();
        btn.setGraphic(content); btn.setContentDisplay(javafx.scene.control.ContentDisplay.GRAPHIC_ONLY);
        btn.getStyleClass().add("nav-item");
        btn.setPrefWidth(200); btn.setMaxWidth(200); btn.setMinWidth(200);
        btn.setPadding(new Insets(0));
        btn.setTooltip(new Tooltip(label));
        btn.selectedProperty().addListener((o,ov,v) -> {
            tx.setStyle("-fx-text-fill: " + (v ? SIDEBAR_TEXT_ACTIVE : SIDEBAR_TEXT) + "; -fx-font-size: 13px; -fx-font-weight: " + (v ? "bold" : "500") + ";");
        });
        return btn;
    }

    // ════════════════════════════════════════════════════════════════
    // 驾驶舱视图 — 集群概览指标卡
    // ════════════════════════════════════════════════════════════════

    private void showDashboard() {
        currentView = "dashboard"; selectNav(navDashboardBtn);
        setTopicFiltersVisible(false);
        // 停止之前的驾驶舱刷新定时器
        if (dashboardTimeline != null) { dashboardTimeline.stop(); dashboardTimeline = null; }
        // 驾驶舱不需要左侧列表——隐藏列表面板
        setListPanelVisible(false);
        leftListTitle.setText("集群概览");
        leftList.getItems().clear();
        detailTabs.getTabs().clear();

        // 创建驾驶舱 Tab
        VBox dashboardBox = new VBox(20); dashboardBox.setPadding(new Insets(24));
        dashboardBox.setStyle("-fx-background-color: " + N_50 + ";");

        // 标题
        Label title = new Label("集群驾驶舱");
        title.setStyle("-fx-font-family: " + FONT_DISPLAY + "; -fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: " + N_900 + ";");
        Label subtitle = new Label("实时监控 RocketMQ 集群运行状态，数据每 5 秒自动刷新");
        subtitle.setStyle("-fx-font-size: 14px; -fx-text-fill: " + N_500 + "; -fx-padding: 0 0 8 0;");
        dashboardBox.getChildren().addAll(title, subtitle);

        // 指标卡网格（4列）
        TilePane metricGrid = new TilePane();
        metricGrid.setPrefColumns(4); metricGrid.setHgap(16); metricGrid.setVgap(16);

        // 创建指标卡占位
        VBox brokerCard = createMetricCard("BROKER 节点", "--", "\u25CF 在线", "metric-trend");
        VBox topicCard = createMetricCard("TOPIC 总数", "--", "\u25CF 活跃", "metric-trend");
        VBox consumerCard = createMetricCard("消费组", "--", "\u25CF 活跃", "metric-trend");
        VBox tpsCard = createMetricCard("消息 TPS", "--", "\u25CF 正常", "metric-trend");
        metricGrid.getChildren().addAll(brokerCard, topicCard, consumerCard, tpsCard);
        // 保存指标卡引用（用于5秒刷新更新）
        dashboardBrokerCard = brokerCard; dashboardTopicCard = topicCard; dashboardConsumerCard = consumerCard; dashboardTpsCard = tpsCard;
        dashboardBox.getChildren().add(metricGrid);

        Tab tab = new Tab("驾驶舱"); tab.setClosable(false); tab.setUserData("dashboard"); tab.setContent(dashboardBox);
        detailTabs.getTabs().add(tab);

        // 加载数据 — 一次性获取全部驾驶舱数据（2 次核心 API + 并行消费组查询）
        loadData("驾驶舱", () -> {
            Map<String,Object> data = service.getDashboardData();
            final String clusterName = String.valueOf(data.get("clusterName"));
            final int brokerCount = (int) data.get("brokerCount");
            final int topicCount = (int) data.get("topicCount");
            final int consumerCount = (int) data.get("consumerCount");
            final double fTps = (double) data.get("totalTps");

            // 更新指标卡
            Platform.runLater(() -> {
                updateMetricCard(brokerCard, "BROKER 节点", String.valueOf(brokerCount), "\u25CF 在线", "metric-trend");
                updateMetricCard(topicCard, "TOPIC 总数", String.valueOf(topicCount), "\u25CF 活跃", "metric-trend");
                updateMetricCard(consumerCard, "消费组", String.valueOf(consumerCount), "\u25CF 活跃", "metric-trend");
                updateMetricCard(tpsCard, "消息 TPS", String.format("%.1f", fTps), fTps > 0 ? "\u25CF 正常" : "\u25CF 空闲", fTps > 0 ? "metric-trend" : "metric-trend-warn");

                bottomStatusBar.setText("集群: " + clusterName + "  |  Broker: " + brokerCount + "  |  Topic: " + topicCount + "  |  消费组: " + consumerCount);
            });
        });

        // 5秒自动刷新定时器
        dashboardTimeline = new Timeline(new KeyFrame(Duration.seconds(5), e -> refreshDashboardData()));
        dashboardTimeline.setCycleCount(Animation.INDEFINITE);
        dashboardTimeline.play();
    }

    /** 驾驶舱数据刷新（5秒定时器回调） */
    private void refreshDashboardData() {
        loadData("驾驶舱刷新", () -> {
            Map<String,Object> data = service.getDashboardData();
            final String clusterName = String.valueOf(data.get("clusterName"));
            final int brokerCount = (int) data.get("brokerCount");
            final int topicCount = (int) data.get("topicCount");
            final int consumerCount = (int) data.get("consumerCount");
            final double fTps = (double) data.get("totalTps");

            Platform.runLater(() -> {
                if (dashboardBrokerCard != null) updateMetricCard(dashboardBrokerCard, "BROKER 节点", String.valueOf(brokerCount), "\u25CF 在线", "metric-trend");
                if (dashboardTopicCard != null) updateMetricCard(dashboardTopicCard, "TOPIC 总数", String.valueOf(topicCount), "\u25CF 活跃", "metric-trend");
                if (dashboardConsumerCard != null) updateMetricCard(dashboardConsumerCard, "消费组", String.valueOf(consumerCount), "\u25CF 活跃", "metric-trend");
                if (dashboardTpsCard != null) updateMetricCard(dashboardTpsCard, "消息 TPS", String.format("%.1f", fTps), fTps > 0 ? "\u25CF 正常" : "\u25CF 空闲", fTps > 0 ? "metric-trend" : "metric-trend-warn");
                bottomStatusBar.setText("集群: " + clusterName + "  |  Broker: " + brokerCount + "  |  Topic: " + topicCount + "  |  消费组: " + consumerCount);
            });
        });
    }

    /**
     * 创建指标卡
     */
    private VBox createMetricCard(String label, String value, String trend, String trendClass) {
        VBox card = new VBox(8); card.getStyleClass().add("metric-card");
        Label lbl = new Label(label); lbl.getStyleClass().add("metric-label");
        Label val = new Label(value); val.getStyleClass().add("metric-value");
        Label trd = new Label(trend); trd.getStyleClass().add(trendClass);
        card.getChildren().addAll(lbl, val, trd);
        return card;
    }

    private void updateMetricCard(VBox card, String label, String value, String trend, String trendClass) {
        if (card.getChildren().size() >= 3) {
            ((Label)card.getChildren().get(0)).setText(label);
            ((Label)card.getChildren().get(1)).setText(value);
            Label trd = (Label)card.getChildren().get(2);
            trd.setText(trend); trd.getStyleClass().setAll(trendClass);
        }
    }

    // ════════════════════════════════════════════════════════════════
    // Broker 视图
    // ════════════════════════════════════════════════════════════════

    private void showBrokers() {
        currentView = "brokers"; selectNav(navBrokerBtn); leftListTitle.setText("Broker 列表");
        setTopicFiltersVisible(false);
        // 停止驾驶舱刷新定时器
        if (dashboardTimeline != null) { dashboardTimeline.stop(); dashboardTimeline = null; }
        setListPanelVisible(true);
        // Broker 列表 — 自定义 CellFactory: name 自动充满 + brokerId/brokerRole 居右，并随选中态切换文字颜色
        leftList.setCellFactory(lv -> new ListCell<String>() {
            private final HBox row;
            private final Label nameLbl, idLbl, roleLbl;
            private String currentRole = "--";

            {
                row = new HBox(6); row.setAlignment(Pos.CENTER_LEFT);
                nameLbl = new Label(); nameLbl.setMinWidth(0); nameLbl.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);
                idLbl = new Label(); idLbl.setMinWidth(28); idLbl.setMaxWidth(28); idLbl.setAlignment(Pos.CENTER_RIGHT);
                roleLbl = new Label(); roleLbl.setMinWidth(50); roleLbl.setMaxWidth(50); roleLbl.setAlignment(Pos.CENTER);
                Region spring = new Region(); HBox.setHgrow(spring, Priority.ALWAYS);
                row.getChildren().addAll(nameLbl, spring, idLbl, roleLbl);
                selectedProperty().addListener((o, ov, v) -> updateStyle());
            }

            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); setText(null); return; }
                String bName = item.contains(" (") ? item.split(" \\(")[0] : item;
                String bAddr = item.contains("(") ? item.replaceAll(".*\\((.*?)\\).*", "$1") : item;
                String bId = "--"; currentRole = "--";
                for (Map<String,Object> b : brokerDataCache) {
                    if (bName.equals(String.valueOf(b.get("name"))) && bAddr.equals(String.valueOf(b.get("brokerAddr")))) {
                        bId = String.valueOf(b.get("brokerId")); currentRole = String.valueOf(b.get("brokerRole")); break;
                    }
                }
                nameLbl.setText(bName); idLbl.setText(bId); roleLbl.setText(currentRole);
                updateStyle();
                setGraphic(row); setText(null);
            }

            private void updateStyle() {
                boolean sel = isSelected();
                String nameFg = sel ? "#ffffff" : "#334155";
                String idFg   = sel ? "rgba(255,255,255,0.85)" : "#94a3b8";
                String roleBg, roleFg;
                if (sel) { roleBg = "rgba(255,255,255,0.22)"; roleFg = "#ffffff"; }
                else if ("MASTER".equals(currentRole)) { roleBg = S_SUCCESS_BG; roleFg = "#047857"; }
                else { roleBg = N_100; roleFg = N_500; }
                nameLbl.setStyle("-fx-text-fill: " + nameFg + "; -fx-font-size: 13px; -fx-font-weight: " + (sel ? "bold" : "500") + ";");
                idLbl.setStyle("-fx-text-fill: " + idFg + "; -fx-font-size: 11px; -fx-font-family: 'JetBrains Mono','SF Mono',monospace; -fx-alignment: CENTER_RIGHT;");
                roleLbl.setStyle("-fx-background-color: " + roleBg + "; -fx-text-fill: " + roleFg + "; -fx-font-size: 9px; -fx-background-radius: 4; -fx-padding: 2px 6px; -fx-font-weight: bold; -fx-alignment: CENTER;");
            }
        });
        detailTabs.getTabs().clear();
        detailTabs.getTabs().addAll(tableTabWithSearch("状态", "broker_info", "name"), tableTabWithSearch("配置", "broker_config", "key"));
        loadData("Brokers", () -> {
            List<Map<String,Object>> brokers = service.getBrokers();
            brokerDataCache = brokers; // 缓存用于 CellFactory 查找
            List<String> names = new ArrayList<>();
            for (Map<String,Object> b : brokers) names.add(b.get("name") + " (" + b.get("brokerAddr") + ")");
            Platform.runLater(() -> { leftList.getItems().setAll(names); clearListSelection(leftList); saveUnfilteredItems(names); bottomStatusBar.setText("Broker: " + names.size() + "  |  集群: DefaultCluster"); });
        });
    }

    // ════════════════════════════════════════════════════════════════
    // Topic 视图
    // ════════════════════════════════════════════════════════════════

    private void showTopics() {
        currentView = "topics"; selectNav(navTopicBtn); leftListTitle.setText("Topic 列表");
        setTopicFiltersVisible(true);
        // 停止驾驶舱刷新定时器
        if (dashboardTimeline != null) { dashboardTimeline.stop(); dashboardTimeline = null; }
        setListPanelVisible(true);
        detailTabs.getTabs().clear();
        detailTabs.getTabs().addAll(msgTab("消息"), tableTab("主题状态", "topic_stats"), tableTab("配置", "topic_config"), tableTab("路由信息", "topic_route"), tableTab("消费者", "topic_consume"), producerTab("生产者"));

        // 发送消息按钮
        HBox topicBtns = new HBox(6); topicBtns.setPadding(new Insets(8,12,8,12));
        Button sendBtn = new Button("发送消息"); sendBtn.setGraphic(svgIcon(IC_SEND, 14, "#ffffff"));
        sendBtn.setContentDisplay(javafx.scene.control.ContentDisplay.LEFT);
        sendBtn.setStyle("-fx-background-color: " + T_600 + "; -fx-text-fill: white; -fx-border-width: 0; -fx-background-radius: 8; -fx-padding: 6px 16px; -fx-font-size: 13px; -fx-cursor: hand;");
        sendBtn.setOnAction(e -> showSendMessageDialog());
        topicBtns.getChildren().add(sendBtn);

        // Topic 列表 — name 自动充满 + TotalMessage/类型 居右，并随选中态切换颜色
        topicTotalMessages.clear();
        leftList.setCellFactory(lv -> new ListCell<String>() {
            private final HBox row;
            private final Label nameLbl, msgLbl, tagLbl;
            private String currentType = "";

            {
                row = new HBox(6); row.setAlignment(Pos.CENTER_LEFT);
                nameLbl = new Label(); nameLbl.setMinWidth(0); nameLbl.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);
                msgLbl = new Label(); msgLbl.setMinWidth(60); msgLbl.setMaxWidth(60); msgLbl.setAlignment(Pos.CENTER_RIGHT);
                tagLbl = new Label(); tagLbl.setMinWidth(46); tagLbl.setMaxWidth(46); tagLbl.setAlignment(Pos.CENTER);
                Region spring = new Region(); HBox.setHgrow(spring, Priority.ALWAYS);
                row.getChildren().addAll(nameLbl, spring, msgLbl);
                selectedProperty().addListener((o, ov, v) -> updateStyle());
            }

            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); setText(null); return; }
                currentType = getTopicType(item);
                String totalMsg = topicTotalMessages.containsKey(item) ? formatNumber(topicTotalMessages.get(item)) : "--";
                nameLbl.setText(item); msgLbl.setText(totalMsg); tagLbl.setText(currentType);
                if (!currentType.isEmpty() && !row.getChildren().contains(tagLbl)) row.getChildren().add(tagLbl);
                else if (currentType.isEmpty()) row.getChildren().remove(tagLbl);
                updateStyle();
                setGraphic(row); setText(null);
            }

            private void updateStyle() {
                boolean sel = isSelected();
                String nameFg = sel ? "#ffffff" : "#334155";
                String msgFg  = sel ? "rgba(255,255,255,0.85)" : "#94a3b8";
                String tagBg, tagFg;
                if (sel) { tagBg = "rgba(255,255,255,0.22)"; tagFg = "#ffffff"; }
                else switch (currentType) {
                    case "SYSTEM": tagBg = S_ERROR_BG; tagFg = "#b91c1c"; break;
                    case "RETRY":  tagBg = S_WARNING_BG; tagFg = "#b45309"; break;
                    default:       tagBg = N_100; tagFg = N_500; break;
                }
                nameLbl.setStyle("-fx-text-fill: " + nameFg + "; -fx-font-size: 13px; -fx-font-weight: " + (sel ? "bold" : "normal") + ";");
                msgLbl.setStyle("-fx-text-fill: " + msgFg + "; -fx-font-size: 11px; -fx-font-family: 'JetBrains Mono','SF Mono',monospace; -fx-alignment: CENTER_RIGHT;");
                tagLbl.setStyle("-fx-background-color: " + tagBg + "; -fx-text-fill: " + tagFg + "; -fx-font-size: 9px; -fx-background-radius: 4; -fx-padding: 2px 6px; -fx-font-weight: bold; -fx-alignment: CENTER;");
            }
        });

        loadData("Topics", () -> {
            allTopics = service.getTopics();
            Platform.runLater(() -> applyTopicFilter());
            // 后台获取 TotalMessage（先显示列表，再补充数据）
            Map<String, Long> msgCounts = new HashMap<>();
            for (String topic : allTopics) {
                try {
                    List<Map<String,Object>> stats = service.getTopicStats(topic);
                    long total = 0;
                    for (Map<String,Object> q : stats) { total += (toLong(q.get("maxOffset")) - toLong(q.get("minOffset"))); }
                    msgCounts.put(topic, total);
                } catch (Exception ignored) {}
            }
            Platform.runLater(() -> { topicTotalMessages.putAll(msgCounts); leftList.refresh(); });
        });
    }

    private String getTopicType(String topic) {
        if (topic.startsWith("%RETRY%")) return "RETRY";
        if (topic.startsWith("%DLQ%")) return "DLQ";
        if (topic.startsWith("SCHEDULE_TOPIC") || topic.startsWith("RMQ_SYS_") || topic.startsWith("DefaultCluster")
                || topic.startsWith("TBW102") || topic.startsWith("BenchmarkTest") || topic.startsWith("OFFSET")
                || topic.startsWith("rmq_sys_")) return "SYSTEM";
        return "";
    }

    /**
     * 控制底部 Topic 分类过滤器的可见性
     * SYSTEM/RETRY/DLQ 是 Topic 的分类标签，仅在 Topic 视图下显示
     */
    private void setTopicFiltersVisible(boolean visible) {
        filterSystem.setVisible(visible);    filterSystem.setManaged(visible);
        filterRetry.setVisible(visible);     filterRetry.setManaged(visible);
        filterDlq.setVisible(visible);       filterDlq.setManaged(visible);
    }

    /**
     * 列表搜索框实时过滤 — 输入关键字自动过滤左侧列表项
     * 对 Topic 视图使用 allTopics 过滤，其他视图直接过滤 leftList 当前项
     */
    private List<String> unfilteredItems = new ArrayList<>();

    private void applyListFilter(String keyword) {
        String kw = keyword.trim().toLowerCase();
        if (currentView.equals("topics")) {
            // Topic 视图：基于 allTopics 过滤（考虑 SYSTEM/RETRY/DLQ 标签）
            boolean showSys = filterSystem.isSelected();
            boolean showRetry = filterRetry.isSelected();
            boolean showDlq = filterDlq.isSelected();
            List<String> filtered = new ArrayList<>();
            for (String t : allTopics) {
                String type = getTopicType(t);
                if (type.equals("SYSTEM") && !showSys) continue;
                if (type.equals("RETRY") && !showRetry) continue;
                if (type.equals("DLQ") && !showDlq) continue;
                if (!kw.isEmpty() && !t.toLowerCase().contains(kw)) continue;
                filtered.add(t);
            }
            leftList.getItems().setAll(filtered);
            clearListSelection(leftList);
            bottomStatusBar.setText("Topic: " + filtered.size() + "/" + allTopics.size());
        } else {
            // 其他视图：基于保存的原始列表过滤
            if (kw.isEmpty()) {
                leftList.getItems().setAll(unfilteredItems);
            } else {
                List<String> filtered = new ArrayList<>();
                for (String item : unfilteredItems) {
                    if (item.toLowerCase().contains(kw)) filtered.add(item);
                }
                leftList.getItems().setAll(filtered);
            }
            clearListSelection(leftList);
        }
    }

    /** 保存未过滤的列表数据（加载完成后调用） */
    private void saveUnfilteredItems(List<String> items) {
        unfilteredItems = new ArrayList<>(items);
    }

    /** 切换连接 — 断开当前，连接到选中的配置 */
    private void doSwitchConnection(String name, String ns) {
        // 查找完整配置
        final String entry = name + " (" + ns + ")";
        final ConnectionConfig cfg = connectionConfigs.getOrDefault(entry, new ConnectionConfig(name, ns));
        // 预热目标连接（与断开并行执行，减少等待时间）
        service.preWarm(cfg);
        try { service.disconnect(); } catch (Throwable t) { /* 忽略 */ }
        currentSelectedItem = "";
        new Thread(() -> { try {
            service.connect(cfg);
            Platform.runLater(() -> {
                connSelector.setValue(entry);
                showContentPage(); showDashboard();
            });
        } catch (Exception e) { Platform.runLater(() -> { statusErr(connStatusLabel, e.getMessage()); }); } }, "switch-conn").start();
    }

    private void applyTopicFilter() {
        List<String> filtered = new ArrayList<>();
        boolean showSys = filterSystem.isSelected();
        boolean showRetry = filterRetry.isSelected();
        boolean showDlq = filterDlq.isSelected();
        for (String t : allTopics) {
            String type = getTopicType(t);
            if (type.equals("SYSTEM") && !showSys) continue;
            if (type.equals("RETRY") && !showRetry) continue;
            if (type.equals("DLQ") && !showDlq) continue;
            filtered.add(t);
        }
        leftList.getItems().setAll(filtered);
        bottomStatusBar.setText("Topic: " + filtered.size() + "/" + allTopics.size());
    }

    // ════════════════════════════════════════════════════════════════
    // Consumer 视图
    // ════════════════════════════════════════════════════════════════

    private void showConsumers() {
        currentView = "consumers"; selectNav(navConsumerBtn); leftListTitle.setText("消费组列表");
        setTopicFiltersVisible(false);
        // 停止驾驶舱刷新定时器
        if (dashboardTimeline != null) { dashboardTimeline.stop(); dashboardTimeline = null; }
        setListPanelVisible(true);
        leftList.setCellFactory(null);
        detailTabs.getTabs().clear();
        detailTabs.getTabs().addAll(consumerClientsTab("客户端"), consumerOffsetsTab("消费进度"));
        loadData("Consumers", () -> {
            List<Map<String,Object>> groups = service.getConsumerGroups();
            List<String> names = new ArrayList<>();
            for (Map<String,Object> g : groups) names.add(String.valueOf(g.get("group")));
            Platform.runLater(() -> { leftList.getItems().setAll(names); clearListSelection(leftList); saveUnfilteredItems(names); bottomStatusBar.setText("消费组: " + names.size()); });
        });
    }

    /** 消费者组「客户端」Tab — 顶部表单 + Client Connections 表 + Client Subscriptions 表 */
    private Tab consumerClientsTab(String title) {
        Tab tab = new Tab(title); tab.setClosable(false); tab.setUserData("consumer_clients");
        VBox box = new VBox(); box.setStyle("-fx-background-color: #ffffff;");

        // ── 表单/概要区 ──
        VBox formBox = new VBox(); formBox.setPadding(new Insets(16));
        formBox.setStyle("-fx-background-color: " + N_50 + "; -fx-border-color: " + N_200 + "; -fx-border-width: 0 0 1 0;");
        Label formTitle = new Label("消费组信息"); formTitle.setStyle("-fx-font-family: " + FONT_DISPLAY + "; -fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: " + N_700 + "; -fx-padding: 0 0 8 0;");
        formBox.getChildren().add(formTitle);
        box.getChildren().add(formBox);

        // ── Client Connections 区 ──
        Label connTitle = new Label("Client Connections");
        connTitle.setStyle("-fx-font-family: " + FONT_DISPLAY + "; -fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: " + N_700 + "; -fx-padding: 12px 16px 6px 16px;");
        box.getChildren().add(connTitle);
        TableView<Map<String,Object>> connTable = new TableView<>(); connTable.getStyleClass().add("table-view");
        connTable.setPlaceholder(new Label("请先在左侧选择一个消费组"));
        VBox.setVgrow(connTable, Priority.ALWAYS);
        box.getChildren().add(connTable);

        // ── Client Subscriptions 区 ──
        Label subTitle = new Label("Client Subscriptions");
        subTitle.setStyle("-fx-font-family: " + FONT_DISPLAY + "; -fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: " + N_700 + "; -fx-padding: 12px 16px 6px 16px;");
        box.getChildren().add(subTitle);
        TableView<Map<String,Object>> subTable = new TableView<>(); subTable.getStyleClass().add("table-view");
        subTable.setPlaceholder(new Label("请先在左侧选择一个消费组"));
        subTable.setPrefHeight(180);
        box.getChildren().add(subTable);

        tab.setContent(box);
        return tab;
    }

    /** 消费者组「消费进度」Tab — 操作按钮 + 详细偏移表 */
    private Tab consumerOffsetsTab(String title) {
        Tab tab = new Tab(title); tab.setClosable(false); tab.setUserData("consumer_offsets");

        VBox box = new VBox(); box.setStyle("-fx-background-color: #ffffff;");

        // ── 操作按钮栏 ──
        HBox btnBar = new HBox(8); btnBar.setPadding(new Insets(12, 16, 12, 16));
        btnBar.setStyle("-fx-background-color: " + N_50 + "; -fx-border-color: " + N_200 + "; -fx-border-width: 0 0 1 0;");

        Button skipBtn = new Button("跳过消息堆积"); skipBtn.getStyleClass().add("btn-secondary");
        skipBtn.setStyle("-fx-background-color: " + S_WARNING_BG + "; -fx-text-fill: #b45309; -fx-border-color: #fde68a; -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8; -fx-cursor: hand; -fx-padding: 6px 16px; -fx-font-size: 13px;");
        skipBtn.setOnAction(e -> {
            String group = currentSelectedItem;
            if (group.isEmpty()) return;
            Alert conf = new Alert(Alert.AlertType.CONFIRMATION, "确认跳过消费组 \"" + group + "\" 的所有消息堆积？\n这将把所有队列的消费位点设置为 Broker 最大位点。");
            conf.setHeaderText("跳过消息堆积");
            java.util.Optional<ButtonType> r = conf.showAndWait();
            if (r.get() != ButtonType.OK) return;
            skipBtn.setDisable(true);
            loadData("跳过堆积", () -> {
                try {
                    String msg = service.skipAccumulation(group);
                    Platform.runLater(() -> { bottomStatusBar.setText(msg); refreshCurrentTab(); });
                } catch (Exception ex) {
                    Platform.runLater(() -> bottomStatusBar.setText("跳过堆积失败: " + ex.getMessage()));
                } finally {
                    Platform.runLater(() -> skipBtn.setDisable(false));
                }
            });
        });

        Button resetOffsetBtn = new Button("重置偏移量（队列位点）"); resetOffsetBtn.getStyleClass().add("btn-secondary");
        resetOffsetBtn.setStyle("-fx-background-color: " + S_INFO_BG + "; -fx-text-fill: #0369a1; -fx-border-color: #bae6fd; -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8; -fx-cursor: hand; -fx-padding: 6px 16px; -fx-font-size: 13px;");
        resetOffsetBtn.setOnAction(e -> {
            String group = currentSelectedItem;
            if (group.isEmpty()) return;
            TextInputDialog dlg = new TextInputDialog("0");
            styleDialog(dlg);
            dlg.setTitle("重置偏移量");
            dlg.setHeaderText("重置消费组 \"" + group + "\" 的偏移量（队列位点）");
            dlg.setContentText("请输入目标位点:");
            java.util.Optional<String> result = dlg.showAndWait();
            if (!result.isPresent()) return;
            long targetOffset;
            try { targetOffset = Long.parseLong(result.get().trim()); } catch (NumberFormatException ex) { bottomStatusBar.setText("无效的位点数字"); return; }
            resetOffsetBtn.setDisable(true);
            loadData("重置位点", () -> {
                try {
                    String msg = service.resetOffsetByQueue(group, targetOffset);
                    Platform.runLater(() -> { bottomStatusBar.setText(msg); refreshCurrentTab(); });
                } catch (Exception ex) {
                    Platform.runLater(() -> bottomStatusBar.setText("重置位点失败: " + ex.getMessage()));
                } finally {
                    Platform.runLater(() -> resetOffsetBtn.setDisable(false));
                }
            });
        });

        Button resetTimeBtn = new Button("重置偏移量（时间戳）"); resetTimeBtn.getStyleClass().add("btn-secondary");
        resetTimeBtn.setStyle("-fx-background-color: " + T_50 + "; -fx-text-fill: " + T_700 + "; -fx-border-color: " + T_200 + "; -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8; -fx-cursor: hand; -fx-padding: 6px 16px; -fx-font-size: 13px;");
        resetTimeBtn.setOnAction(e -> {
            String group = currentSelectedItem;
            if (group.isEmpty()) return;
            TextInputDialog dlg = new TextInputDialog();
            styleDialog(dlg);
            dlg.setTitle("重置偏移量");
            dlg.setHeaderText("按时间戳重置消费组 \"" + group + "\" 的偏移量");
            dlg.setContentText("请输入时间 (yyyy-MM-dd HH:mm:ss):");
            java.util.Optional<String> result = dlg.showAndWait();
            if (!result.isPresent()) return;
            long timestamp;
            try { timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(result.get().trim()).getTime(); }
            catch (Exception ex) { bottomStatusBar.setText("时间格式错误，请使用 yyyy-MM-dd HH:mm:ss"); return; }
            resetTimeBtn.setDisable(true);
            loadData("重置时间戳", () -> {
                try {
                    String msg = service.resetOffsetByTimestamp(group, timestamp);
                    Platform.runLater(() -> { bottomStatusBar.setText(msg); refreshCurrentTab(); });
                } catch (Exception ex) {
                    Platform.runLater(() -> bottomStatusBar.setText("重置时间戳失败: " + ex.getMessage()));
                } finally {
                    Platform.runLater(() -> resetTimeBtn.setDisable(false));
                }
            });
        });

        btnBar.getChildren().addAll(skipBtn, resetOffsetBtn, resetTimeBtn);
        box.getChildren().add(btnBar);

        // ── 偏移详情表 ──
        TableView<Map<String,Object>> table = new TableView<>(); table.getStyleClass().add("table-view");
        table.setPlaceholder(new Label("请先在左侧选择一个消费组"));
        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().add(table);

        tab.setContent(box);
        return tab;
    }

    /** 刷新当前选中的 Tab（不重新加载整个视图） */
    private void refreshCurrentTab() {
        Tab tab = detailTabs.getSelectionModel().getSelectedItem();
        if (tab != null) onTabSelect(tab);
    }

    // ════════════════════════════════════════════════════════════════
    // 消息追踪视图
    // ════════════════════════════════════════════════════════════════

    private void showTrace() {
        currentView = "trace"; selectNav(navTraceBtn);
        setTopicFiltersVisible(false);
        // 停止驾驶舱刷新定时器
        if (dashboardTimeline != null) { dashboardTimeline.stop(); dashboardTimeline = null; }
        // 消息轨迹不需要左侧列表——隐藏列表面板（含搜索框和刷新按钮）
        setListPanelVisible(false);
        leftList.setCellFactory(null);
        detailTabs.getTabs().clear();

        VBox traceBox = new VBox(16); traceBox.setPadding(new Insets(36, 48, 36, 48));
        traceBox.setStyle("-fx-background-color: #ffffff;");

        Label title = new Label("消息轨迹");
        title.setStyle("-fx-font-family: " + FONT_DISPLAY + "; -fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: " + T_700 + ";");
        traceBox.getChildren().add(title);

        HBox inputRow = new HBox(12); inputRow.setAlignment(Pos.CENTER_LEFT);

        // 字段选择下拉框 — MsgID / MsgKey
        ComboBox<String> fieldSelector = new ComboBox<>();
        fieldSelector.getItems().addAll("MsgID", "MsgKey");
        fieldSelector.setValue("MsgID");
        fieldSelector.getStyleClass().add("combo-box");
        fieldSelector.setPrefWidth(100);
        fieldSelector.setStyle("-fx-font-size: 13px; -fx-font-weight: 500;");

        // 主题下拉框（仅 MsgKey 时显示）
        ComboBox<String> topicSelector = new ComboBox<>();
        topicSelector.getStyleClass().add("combo-box");
        topicSelector.setPrefWidth(220);
        topicSelector.setStyle("-fx-font-size: 13px;");
        topicSelector.setPromptText("选择主题");
        topicSelector.setVisible(false);
        topicSelector.setManaged(false);

        TextField queryField = new TextField(); queryField.getStyleClass().add("text-input"); queryField.setPrefWidth(360);
        queryField.setPromptText("输入消息ID...");

        // 主题下拉框加载标记，避免重复加载
        final boolean[] topicsLoaded = {false};

        // 切换字段时更新提示文字和主题下拉框显隐
        fieldSelector.setOnAction(e -> {
            String field = fieldSelector.getValue();
            boolean isKey = field.equals("MsgKey");
            queryField.setPromptText(isKey ? "输入消息Key..." : "输入消息ID...");
            topicSelector.setVisible(isKey);
            topicSelector.setManaged(isKey);
            if (isKey && !topicsLoaded[0]) {
                // 后台加载主题列表
                loadData("加载主题列表", () -> {
                    List<String> topics = service.getTopics();
                    Collections.sort(topics);
                    Platform.runLater(() -> {
                        topicSelector.getItems().clear();
                        topicSelector.getItems().addAll(topics);
                        topicsLoaded[0] = true;
                    });
                });
            }
        });

        Button queryBtn = new Button("查询"); queryBtn.getStyleClass().add("btn-primary"); queryBtn.setStyle("-fx-padding: 0 24px;");
        inputRow.getChildren().addAll(fieldSelector, topicSelector, queryField, queryBtn);
        traceBox.getChildren().add(inputRow);

        TextArea resultArea = new TextArea(); resultArea.setEditable(false); resultArea.setWrapText(true);
        resultArea.getStyleClass().add("code-area");
        resultArea.setPromptText("查询结果将显示在此...");
        VBox.setVgrow(resultArea, Priority.ALWAYS); traceBox.getChildren().add(resultArea);

        queryBtn.setOnAction(e -> {
            String queryValue = queryField.getText().trim();
            String queryField_ = fieldSelector.getValue(); // MsgID or MsgKey
            String selectedTopic = topicSelector.getValue();

            // MsgKey 模式：必须选择主题且输入关键字
            if (queryField_.equals("MsgKey")) {
                if (selectedTopic == null || selectedTopic.trim().isEmpty()) {
                    resultArea.setText("请先选择主题，再输入关键字进行查询。");
                    return;
                }
            }
            if (queryValue.isEmpty()) return;

            queryBtn.setDisable(true);
            resultArea.setText("查询中...");

            loadData("消息轨迹", () -> {
                try {
                if (queryField_.equals("MsgID")) {
                    // 按 MsgID 查询 — 遍历 topic 查找
                    List<String> topics = service.getTopics();
                    Map<String,Object> found = null;
                    for (String topic : topics) {
                        try { found = service.viewMessage(topic, queryValue); if (found != null && !found.isEmpty()) break; } catch (Exception ignored) {}
                    }
                    final Map<String,Object> result = found;
                    Platform.runLater(() -> {
                        if (result != null && !result.isEmpty()) {
                            StringBuilder sb = new StringBuilder();
                            sb.append("═══ 消息详情 (MsgID) ═══\n\n");
                            for (Map.Entry<String,Object> en : result.entrySet()) {
                                sb.append(en.getKey()).append(": ").append(fmt(en.getValue())).append("\n");
                            }
                            resultArea.setText(sb.toString());
                            bottomStatusBar.setText("找到消息: " + queryValue);
                        } else {
                            resultArea.setText("未找到消息: " + queryValue);
                            bottomStatusBar.setText("未找到消息");
                        }
                    });
                } else {
                    // 按 MsgKey 查询 — 在指定主题中搜索
                    List<Map<String,Object>> msgs = service.queryMessagesByKey(selectedTopic, queryValue);
                    final List<Map<String,Object>> resultList = msgs;
                    Platform.runLater(() -> {
                        if (resultList != null && !resultList.isEmpty()) {
                            StringBuilder sb = new StringBuilder();
                            sb.append("═══ 消息轨迹 (MsgKey: ").append(queryValue)
                              .append(" | Topic: ").append(selectedTopic)
                              .append(" | 共 ").append(resultList.size()).append(" 条) ═══\n\n");
                            for (int i = 0; i < resultList.size(); i++) {
                                Map<String,Object> msg = resultList.get(i);
                                sb.append("── 消息 #").append(i + 1).append(" ──\n");
                                for (Map.Entry<String,Object> en : msg.entrySet()) {
                                    sb.append("  ").append(en.getKey()).append(": ").append(fmt(en.getValue())).append("\n");
                                }
                                sb.append("\n");
                            }
                            resultArea.setText(sb.toString());
                            bottomStatusBar.setText("找到 " + resultList.size() + " 条消息");
                        } else {
                            resultArea.setText("未找到消息 (Key: " + queryValue + ", Topic: " + selectedTopic + ")");
                            bottomStatusBar.setText("未找到消息");
                        }
                    });
                }
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        resultArea.setText("查询失败: " + ex.getMessage());
                        bottomStatusBar.setText("查询失败");
                    });
                } finally {
                    // 无论成功失败，必须恢复查询按钮
                    Platform.runLater(() -> queryBtn.setDisable(false));
                }
            });
        });

        Tab tab = new Tab("消息轨迹"); tab.setClosable(false); tab.setUserData("trace"); tab.setContent(traceBox);
        detailTabs.getTabs().add(tab);
        leftList.getItems().clear();
        bottomStatusBar.setText("输入消息ID或Key进行轨迹查询");
    }

    // ════════════════════════════════════════════════════════════════
    // 导航选择
    // ════════════════════════════════════════════════════════════════

    private void selectNav(ToggleButton sel) {
        for (ToggleButton b : new ToggleButton[]{navDashboardBtn, navBrokerBtn, navTopicBtn, navConsumerBtn, navTraceBtn}) {
            if (b != null) b.setSelected(b == sel);
        }
    }

    private void onLeftListSelect(String item) {
        if (detailTabs.getTabs().isEmpty()) return;
        Tab t = detailTabs.getTabs().get(0);
        detailTabs.getSelectionModel().select(t);
        onTabSelect(t);
    }

    private void onTabSelect(Tab tab) {
        String type = (String) tab.getUserData();
        if (type == null || type.equals("messages") || type.equals("trace") || type.equals("dashboard")) return;
        String item = currentSelectedItem;
        if (item.isEmpty()) return;

        switch (type) {
            case "broker_info":
                String bn = item.split(" \\(")[0];
                String bAddr = item.contains("(") ? item.replaceAll(".*\\((.*?)\\).*","$1") : item;
                loadData("状态", () -> {
                    List<Map<String,Object>> brokers = service.getBrokers();
                    List<Map<String,Object>> rows = new ArrayList<>();
                    for (Map<String,Object> b : brokers) {
                        if (bn.equals(String.valueOf(b.get("name"))) && bAddr.equals(String.valueOf(b.get("brokerAddr")))) {
                            for (Map.Entry<String,Object> e : b.entrySet()) rows.add(kvRow(e.getKey(), e.getValue()));
                        }
                    }
                    // 补充运行时指标（runtime: brokerActive, msgPutTps, dispatchMaxBuffer, etc.）
                    try {
                        Map<String,Object> runtime = service.getBrokerRuntimeInfo(bAddr);
                        for (Map.Entry<String,Object> e : runtime.entrySet()) rows.add(kvRow("runtime." + e.getKey(), e.getValue()));
                    } catch (Exception ignored) {}
                    Platform.runLater(() -> fillTab(tab, rows, "name","value"));
                });
                break;
            case "broker_config":
                String addr2 = item.contains("(") ? item.replaceAll(".*\\((.*?)\\).*","$1") : item;
                loadData("配置", () -> {
                    List<Map<String,Object>> cfg = service.getBrokerConfig(addr2);
                    Platform.runLater(() -> fillTab(tab, cfg, "key","value"));
                });
                break;
            case "topic_stats":
                loadData("主题状态", () -> { List<Map<String,Object>> s = service.getTopicStats(item); Platform.runLater(() -> fillTab(tab, s, "broker","queueId","minOffset","maxOffset","lastUpdate")); });
                break;
            case "topic_config":
                loadData("配置", () -> { List<Map<String,Object>> c = service.getTopicConfig(item); Platform.runLater(() -> fillTab(tab, c, "brokerName","ReadQueueNums","WriteQueueNums","Permission","Order","Attributes")); });
                break;
            case "topic_route":
                loadData("路由", () -> { List<Map<String,Object>> r = service.getTopicRouteInfo(item); Platform.runLater(() -> fillTab(tab, r, "brokerName","BrokerId","BrokerAddress")); });
                break;
            case "topic_consume":
                loadData("消费者", () -> { List<Map<String,Object>> cs = service.getTopicConsumerDetails(item); Platform.runLater(() -> fillTab(tab, cs, "ConsumerGroupName","BrokerName","QueueId","ConsumerClientId","ConsumerClientAddress","BrokerOffset","ConsumerOffset","Diff","PullOffset","LastTimeStamp")); });
                break;
            case "consumer_clients":
                loadData("客户端", () -> {
                    // 获取连接元信息（表单数据）
                    Map<String,Object> connInfo = service.getConsumerConnectionInfo(item);
                    // 获取客户端连接列表
                    List<Map<String,Object>> clients = service.getConsumerClients(item);
                    // 获取订阅信息
                    List<Map<String,Object>> subscriptions = service.getConsumerSubscriptions(item);
                    Platform.runLater(() -> {
                        if (!(tab.getContent() instanceof VBox)) return;
                        VBox vbox = (VBox) tab.getContent();
                        // 填充表单区 — 第一个子节点是 formBox (VBox)
                        if (vbox.getChildren().size() > 0 && vbox.getChildren().get(0) instanceof VBox) {
                            VBox formBox = (VBox) vbox.getChildren().get(0);
                            formBox.getChildren().clear();
                            Label formTitle = new Label("消费组信息"); formTitle.setStyle("-fx-font-family: " + FONT_DISPLAY + "; -fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: " + N_700 + "; -fx-padding: 0 0 8 0;");
                            formBox.getChildren().add(formTitle);
                            // KV 行
                            for (Map.Entry<String,Object> e : connInfo.entrySet()) {
                                HBox kvRow = new HBox(); kvRow.setStyle("-fx-alignment: CENTER_LEFT; -fx-padding: 4px 0; -fx-border-color: #f1f5f9; -fx-border-width: 0 0 1 0;");
                                Label k = new Label(e.getKey()); k.setStyle("-fx-text-fill: #64748b; -fx-font-size: 12px; -fx-font-family: 'JetBrains Mono','SF Mono',monospace; -fx-pref-width: 140;");
                                Label v = new Label(fmt(e.getValue())); v.setStyle("-fx-text-fill: #0d9488; -fx-font-size: 12px; -fx-font-family: 'JetBrains Mono','SF Mono',monospace;");
                                kvRow.getChildren().addAll(k, v);
                                formBox.getChildren().add(kvRow);
                            }
                        }
                        // 填充 Client Connections 表 — 第3个子节点是 connTable (index 2)
                        for (javafx.scene.Node child : vbox.getChildren()) {
                            if (child instanceof TableView && vbox.getChildren().indexOf(child) == 2) {
                                @SuppressWarnings("unchecked")
                                TableView<Map<String,Object>> connTable = (TableView<Map<String,Object>>) child;
                                fillTableColumns(connTable, clients, "clientId","clientAddr","language","version");
                                break;
                            }
                        }
                        // 填充 Client Subscriptions 表 — 最后一个子节点是 subTable
                        for (int i = vbox.getChildren().size() - 1; i >= 0; i--) {
                            if (vbox.getChildren().get(i) instanceof TableView) {
                                @SuppressWarnings("unchecked")
                                TableView<Map<String,Object>> subTable = (TableView<Map<String,Object>>) vbox.getChildren().get(i);
                                fillTableColumns(subTable, subscriptions, "topic","subExpression","ExpressType");
                                break;
                            }
                        }
                    });
                });
                break;
            case "consumer_offsets":
                loadData("消费进度", () -> {
                    List<Map<String,Object>> offsets = service.getConsumerOffsets(item);
                    Platform.runLater(() -> {
                        if (!(tab.getContent() instanceof VBox)) return;
                        VBox vbox = (VBox) tab.getContent();
                        for (javafx.scene.Node child : vbox.getChildren()) {
                            if (child instanceof TableView) {
                                @SuppressWarnings("unchecked")
                                TableView<Map<String,Object>> table = (TableView<Map<String,Object>>) child;
                                fillTableColumns(table, offsets, "topic","brokerName","queueId","consumerClientId","consumerClientAddress","brokerOffset","consumerOffset","diff","pullOffset","lastTimestamp");
                                break;
                            }
                        }
                    });
                });
                break;
        }
    }

    private Map<String,Object> kvRow(String k, Object v) { Map<String,Object> r = new LinkedHashMap<>(); r.put("name",k); r.put("value",v); return r; }

    /** 表格加载数据后清除默认选中/焦点，避免首行被高亮 */
    private void clearTableSelection(TableView<?> table) {
        table.getSelectionModel().clearSelection();
        table.getFocusModel().focus(-1);
        // 阻止 JavaFX 焦点模型在表格获焦点后自动聚焦首行
        table.focusedProperty().addListener((o, wasF, isF) -> {
            if (isF && table.getSelectionModel().isEmpty()) {
                table.getFocusModel().focus(-1);
            }
        });
    }

    /** 列表加载数据后清除默认选中/焦点，避免首行被高亮 */
    private void clearListSelection(ListView<?> list) {
        list.getSelectionModel().clearSelection();
        list.getFocusModel().focus(-1);
        // 阻止 JavaFX 焦点模型在列表获焦点后自动聚焦首行
        list.focusedProperty().addListener((o, wasF, isF) -> {
            if (isF && list.getSelectionModel().isEmpty()) {
                list.getFocusModel().focus(-1);
            }
        });
    }

    /** 直接给 TableView 设置列并填充数据 */
    @SuppressWarnings("unchecked")
    private void fillTableColumns(TableView<Map<String,Object>> table, List<Map<String,Object>> data, String... cols) {
        table.getColumns().clear();
        for (int i = 0; i < cols.length; i++) {
            String c = cols[i];
            TableColumn<Map<String,Object>,String> col = new TableColumn<>(c);
            col.setCellValueFactory(d -> new SimpleStringProperty(fmt(d.getValue().get(c))));
            if (i < cols.length - 1) {
                col.setPrefWidth(150);
            } else {
                col.prefWidthProperty().bind(table.widthProperty().subtract(
                    javafx.beans.binding.Bindings.size(table.getColumns()).subtract(1).multiply(150).add(18)
                ));
            }
            table.getColumns().add(col);
        }
        table.getItems().setAll(data);
        clearTableSelection(table);
    }

    @SuppressWarnings("unchecked")
    private void fillTab(Tab tab, List<Map<String,Object>> data, String... cols) {
        if (!(tab.getContent() instanceof VBox)) return;
        VBox vbox = (VBox) tab.getContent();
        // 在 VBox 子节点中找到 TableView（可能前面有搜索框）
        TableView<Map<String,Object>> table = null;
        for (javafx.scene.Node child : vbox.getChildren()) {
            if (child instanceof TableView) {
                table = (TableView<Map<String,Object>>) child;
                break;
            }
        }
        if (table == null) return;

        // 保存原始数据用于搜索过滤
        String tabType = (String) tab.getUserData();
        if (tabType != null) tabOriginalData.put(tabType, new ArrayList<>(data));

        table.getColumns().clear();
        for (int i = 0; i < cols.length; i++) {
            String c = cols[i];
            TableColumn<Map<String,Object>,String> col = new TableColumn<>(c);
            col.setCellValueFactory(d -> new SimpleStringProperty(fmt(d.getValue().get(c))));
            if (i < cols.length - 1) {
                col.setPrefWidth(180);
            } else {
                col.prefWidthProperty().bind(table.widthProperty().subtract(
                    javafx.beans.binding.Bindings.size(table.getColumns()).subtract(1).multiply(180).add(18)
                ));
            }
            table.getColumns().add(col);
        }
        table.getItems().setAll(data);
        clearTableSelection(table);
    }

    private String fmt(Object v) { if (v == null) return ""; if (v instanceof Long && (long)v > 1000000000000L) return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date((long)v)); return v.toString(); }

    private long toLong(Object v) { if (v == null) return 0; if (v instanceof Long) return (Long)v; if (v instanceof Number) return ((Number)v).longValue(); try { return Long.parseLong(String.valueOf(v)); } catch (Exception e) { return 0; } }

    private String formatNumber(long n) { if (n >= 1000000) return String.format("%.1fM", n/1000000.0); if (n >= 1000) return String.format("%.1fK", n/1000.0); return String.valueOf(n); }

    private void refreshCurrentView() {
        switch (currentView) {
            case "dashboard": showDashboard(); break;
            case "brokers": showBrokers(); break;
            case "topics": showTopics(); break;
            case "consumers": showConsumers(); break;
            case "trace": showTrace(); break;
        }
    }

    // ════════════════════════════════════════════════════════════════
    // Tab 工厂
    // ════════════════════════════════════════════════════════════════

    private Tab tableTab(String title, String type) {
        Tab tab = new Tab(title); tab.setClosable(false); tab.setUserData(type);
        TableView<Map<String,Object>> table = new TableView<>(); table.getStyleClass().add("table-view");
        table.setPlaceholder(new Label("请先在左侧选择一项"));
        VBox.setVgrow(table, Priority.ALWAYS);
        tab.setContent(new VBox(table) {{ setStyle("-fx-background-color: #ffffff;"); }});
        return tab;
    }

    /** 带搜索框的 Tab — 用于 Broker 状态/配置等需要关键字过滤的场景 */
    private Tab tableTabWithSearch(String title, String type, String filterCol) {
        Tab tab = new Tab(title); tab.setClosable(false); tab.setUserData(type);

        VBox box = new VBox(); box.setStyle("-fx-background-color: #ffffff;");

        // 搜索框
        TextField searchField = new TextField();
        searchField.setPromptText("输入关键字过滤 " + filterCol + "...");
        searchField.getStyleClass().add("search-input");
        HBox searchWrap = new HBox(searchField);
        searchWrap.setPadding(new Insets(8, 10, 4, 10));
        HBox.setHgrow(searchField, Priority.ALWAYS);
        box.getChildren().add(searchWrap);

        // 表格
        TableView<Map<String,Object>> table = new TableView<>(); table.getStyleClass().add("table-view");
        table.setPlaceholder(new Label("请先在左侧选择一项"));
        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().add(table);

        // 搜索过滤逻辑
        searchField.textProperty().addListener((o, ov, kw) -> {
            String tabType = (String) tab.getUserData();
            List<Map<String,Object>> original = tabOriginalData.get(tabType);
            if (original == null) return;
            String key = kw.trim().toLowerCase();
            if (key.isEmpty()) {
                table.getItems().setAll(original);
                clearTableSelection(table);
            } else {
                List<Map<String,Object>> filtered = new ArrayList<>();
                for (Map<String,Object> row : original) {
                    Object val = row.get(filterCol);
                    if (val != null && String.valueOf(val).toLowerCase().contains(key)) {
                        filtered.add(row);
                    }
                }
                table.getItems().setAll(filtered);
                clearTableSelection(table);
            }
        });

        tab.setContent(box);
        return tab;
    }

    /** 生产者 Tab — 需要手动输入生产者组名称查询 */
    private Tab producerTab(String title) {
        Tab tab = new Tab(title); tab.setClosable(false); tab.setUserData("topic_producer");

        VBox box = new VBox(12); box.setPadding(new Insets(16));
        box.setStyle("-fx-background-color: #ffffff;");

        // 搜索行：输入生产者组名 + 查询按钮
        HBox searchRow = new HBox(8); searchRow.setAlignment(Pos.CENTER_LEFT);

        TextField groupField = new TextField(); groupField.setPromptText("输入生产者组名称...");
        groupField.getStyleClass().add("text-input"); groupField.setPrefWidth(320);

        Button queryBtn = new Button("查询"); queryBtn.getStyleClass().add("btn-primary");
        queryBtn.setStyle("-fx-padding: 0 20px;");

        Label hint = new Label("RocketMQ 不支持按 Topic 自动发现生产者，请输入生产者组名称");
        hint.setStyle("-fx-text-fill: " + N_400 + "; -fx-font-size: 12px;");
        HBox.setHgrow(hint, Priority.ALWAYS);

        searchRow.getChildren().addAll(groupField, queryBtn, hint);
        box.getChildren().add(searchRow);

        // 结果表格
        TableView<Map<String,Object>> table = new TableView<>(); table.getStyleClass().add("table-view");
        table.setPlaceholder(new Label("请输入生产者组名称后点击查询"));
        VBox.setVgrow(table, Priority.ALWAYS);

        String[] cols = {"ClientId","ClientAddress","Language","Version"};
        table.getColumns().clear();
        for (int i = 0; i < cols.length; i++) {
            String c = cols[i];
            TableColumn<Map<String,Object>,String> col = new TableColumn<>(c);
            col.setCellValueFactory(d -> new SimpleStringProperty(fmt(d.getValue().get(c))));
            if (i < cols.length - 1) {
                col.setPrefWidth(180);
            } else {
                col.prefWidthProperty().bind(table.widthProperty().subtract(
                    javafx.beans.binding.Bindings.size(table.getColumns()).subtract(1).multiply(180).add(18)
                ));
            }
            table.getColumns().add(col);
        }

        box.getChildren().add(table);

        // 查询按钮逻辑
        queryBtn.setOnAction(e -> {
            String groupName = groupField.getText().trim();
            if (groupName.isEmpty()) return;
            String topic = currentSelectedItem;
            if (topic.isEmpty()) return;
            queryBtn.setDisable(true);
            loadData("生产者", () -> {
                try {
                    List<Map<String,Object>> producers = service.getTopicProducers(groupName, topic);
                    Platform.runLater(() -> {
                        tabOriginalData.put("topic_producer", producers);
                        table.getItems().setAll(producers);
                        clearTableSelection(table);
                        bottomStatusBar.setText("生产者: " + producers.size() + " 个客户端");
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> bottomStatusBar.setText("查询生产者失败: " + ex.getMessage()));
                } finally {
                    Platform.runLater(() -> queryBtn.setDisable(false));
                }
            });
        });

        tab.setContent(box);
        return tab;
    }

    /** 解码 perm 值为可读的权限标签 */
    private String permLabel(int perm) {
        StringBuilder sb = new StringBuilder();
        if ((perm & 2) != 0) sb.append("R");
        if ((perm & 4) != 0) sb.append("W");
        if ((perm & 8) != 0) sb.append("+");
        return sb.length() > 0 ? sb.toString() : String.valueOf(perm);
    }

    private Tab msgTab(String title) {
        Tab tab = new Tab(title); tab.setClosable(false); tab.setUserData("messages");
        VBox box = new VBox(0); box.setStyle("-fx-background-color: #ffffff;");

        // 工具栏
        HBox toolbar = new HBox(6); toolbar.getStyleClass().add("detail-toolbar");
        Button play = new Button("\u25B6 加载"); play.getStyleClass().add("btn-tool");
        Button clear = new Button("\u2716 清空"); clear.getStyleClass().add("btn-tool");
        Separator sep = new Separator(javafx.geometry.Orientation.VERTICAL);
        ToggleGroup rg = new ToggleGroup();
        RadioButton rEar = new RadioButton("最早"); rEar.setToggleGroup(rg); rEar.setSelected(true); rEar.getStyleClass().add("radio-btn");
        RadioButton rLat = new RadioButton("最新"); rLat.setToggleGroup(rg); rLat.getStyleClass().add("radio-btn");
        RadioButton rOff = new RadioButton("Offset"); rOff.setToggleGroup(rg); rOff.getStyleClass().add("radio-btn");
        RadioButton rId = new RadioButton("消息ID"); rId.setToggleGroup(rg); rId.getStyleClass().add("radio-btn");
        RadioButton rKey = new RadioButton("消息Key"); rKey.setToggleGroup(rg); rKey.getStyleClass().add("radio-btn");
        RadioButton rTime = new RadioButton("时间"); rTime.setToggleGroup(rg); rTime.getStyleClass().add("radio-btn");
        Region ts = new Region(); HBox.setHgrow(ts, Priority.ALWAYS);
        Label maxL = new Label("最大条数:"); maxL.setStyle("-fx-text-fill: " + N_400 + "; -fx-font-size: 12px;");
        ComboBox<String> maxBox = new ComboBox<>(); maxBox.getItems().addAll("32","50","100","500"); maxBox.setValue("32"); maxBox.getStyleClass().add("combo-box");
        final boolean[] isTableMode = {false}; // false=列表模式, true=表格模式
        Button viewToggle = new Button("\u2500 表格"); viewToggle.getStyleClass().add("btn-tool");
        toolbar.getChildren().addAll(play, clear, sep, rEar, rLat, rOff, rTime, rId, rKey, ts, maxL, maxBox, viewToggle);
        box.getChildren().add(toolbar);

        // ─── 消息列表 + 消息表格 ──────────
        SplitPane split = new SplitPane(); split.setOrientation(javafx.geometry.Orientation.HORIZONTAL); split.setDividerPositions(0.35);
        // 居中的空数据提示占位符
        java.util.function.Supplier<javafx.scene.Node> emptyPlaceholder = () -> {
            Label lbl = new Label("没有符合条件的记录");
            lbl.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 12px;");
            StackPane pane = new StackPane(lbl); pane.setAlignment(Pos.CENTER);
            return pane;
        };

        ListView<String> msgList = new ListView<>(); msgList.getStyleClass().add("msg-list"); msgList.setPlaceholder(emptyPlaceholder.get());

        // ─── 消息表格 ────────────────────
        TableView<Map<String,Object>> msgTable = new TableView<>(); msgTable.getStyleClass().add("table-view"); msgTable.setPlaceholder(emptyPlaceholder.get());
        String[] msgCols = {"msgId","uniqKey","brokerName","queueId","queueOffset","body","bodySize","storeTimestamp","keys","tags"};
        TableColumn<Map<String,Object>,?> bodyCol = null;
        for (int i = 0; i < msgCols.length; i++) {
            String c = msgCols[i];
            String header;
            switch (c) {
                case "msgId": header = "OffsetMsgId"; break;
                case "uniqKey": header = "UniqKey"; break;
                case "brokerName": header = "BrokerName"; break;
                case "queueId": header = "QueueId"; break;
                case "queueOffset": header = "QueueOffset"; break;
                case "body": header = "MessageBody"; break;
                case "bodySize": header = "BodySize"; break;
                case "storeTimestamp": header = "StoreTimestamp"; break;
                case "keys": header = "Keys"; break;
                case "tags": header = "Tags"; break;
                default: header = c;
            }
            TableColumn<Map<String,Object>,String> col = new TableColumn<>(header);
            col.setCellValueFactory(d -> {
                Object val = d.getValue().get(c);
                if (c.equals("storeTimestamp") && val instanceof Long) {
                    return new SimpleStringProperty(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date((long)val)));
                }
                if (c.equals("bodySize") && val instanceof Number) {
                    return new SimpleStringProperty(val.toString());
                }
                return new SimpleStringProperty(val != null ? val.toString() : "");
            });
            if (c.equals("msgId")) { col.setPrefWidth(180); col.setMinWidth(120); }
            else if (c.equals("uniqKey")) { col.setPrefWidth(180); col.setMinWidth(120); }
            else if (c.equals("body")) { col.setPrefWidth(260); col.setMinWidth(100); }
            else if (c.equals("storeTimestamp")) { col.setPrefWidth(140); col.setMinWidth(120); }
            else if (c.equals("brokerName")) { col.setPrefWidth(100); col.setMinWidth(80); }
            else { col.setPrefWidth(80); col.setMinWidth(60); }
            if (c.equals("body")) bodyCol = col;
            msgTable.getColumns().add(col);
        }
        // MessageBody 列自动充满剩余空间
        if (bodyCol != null) {
            final TableColumn<Map<String,Object>,?> bodyColumnRef = bodyCol;
            msgTable.widthProperty().addListener((obs, oldW, newW) -> {
                double used = 0;
                for (TableColumn<Map<String,Object>,?> col : msgTable.getColumns()) {
                    if (col != bodyColumnRef) used += col.getWidth();
                }
                double remaining = newW.doubleValue() - used - 4; // 4px 滚动条/边距余量
                if (remaining < bodyColumnRef.getMinWidth()) remaining = bodyColumnRef.getMinWidth();
                bodyColumnRef.setPrefWidth(remaining);
            });
        }

        // StackPane 包裹列表和表格，切换显示
        StackPane listStack = new StackPane(msgList, msgTable);
        msgTable.setVisible(false); msgTable.setManaged(false);

        VBox detailBox = new VBox();
        HBox fmtBar = new HBox(8); fmtBar.setPadding(new Insets(6,10,6,10)); fmtBar.setAlignment(Pos.CENTER_LEFT);
        fmtBar.setStyle("-fx-background-color: " + N_50 + "; -fx-border-color: " + N_200 + "; -fx-border-width: 0 0 1 0;");
        ComboBox<String> fmtBox = new ComboBox<>(); fmtBox.getItems().addAll("JSON","RAW","XML","HEX"); fmtBox.setValue("JSON"); fmtBox.getStyleClass().add("combo-box");
        Button copyBtn = new Button("复制"); copyBtn.getStyleClass().add("btn-ghost");
        fmtBar.getChildren().addAll(new Label("格式:") {{ setStyle("-fx-text-fill: " + N_400 + "; -fx-font-size: 12px;"); }}, fmtBox, new Region() {{ HBox.setHgrow(this, Priority.ALWAYS); }}, copyBtn);
        detailBox.getChildren().add(fmtBar);

        TextArea jsonArea = new TextArea(); jsonArea.setEditable(false); jsonArea.setWrapText(true);
        jsonArea.getStyleClass().add("code-area");
        VBox.setVgrow(jsonArea, Priority.ALWAYS); detailBox.getChildren().add(jsonArea);

        HBox metaBar = new HBox(16); metaBar.getStyleClass().add("meta-bar");
        Label m1 = new Label("Broker: -"), m2 = new Label("QueueId: -"), m3 = new Label("Offset: -"), m4 = new Label("时间: -");
        for (Label l : new Label[]{m1,m2,m3,m4}) l.getStyleClass().add("meta-label");
        metaBar.getChildren().addAll(m1,m2,m3,m4);
        detailBox.getChildren().add(metaBar);

        List<Map<String,Object>> msgData = new ArrayList<>();

        // 右键菜单 — 复制 MsgId
        ContextMenu msgCtxMenu = new ContextMenu();
        MenuItem copyMsgIdItem = new MenuItem("复制 MsgId");
        copyMsgIdItem.setOnAction(ev -> {
            String selected = msgList.getSelectionModel().getSelectedItem();
            if (selected != null && !selected.isEmpty()) {
                javafx.scene.input.Clipboard clipboard = javafx.scene.input.Clipboard.getSystemClipboard();
                javafx.scene.input.ClipboardContent content = new javafx.scene.input.ClipboardContent();
                content.putString(selected);
                clipboard.setContent(content);
                bottomStatusBar.setText("已复制 MsgId: " + selected);
            }
        });
        MenuItem copyMsgBodyItem = new MenuItem("复制消息内容");
        copyMsgBodyItem.setOnAction(ev -> {
            String selectedId = msgList.getSelectionModel().getSelectedItem();
            if (selectedId != null) {
                for (Map<String,Object> m : msgData) {
                    if (selectedId.equals(String.valueOf(m.get("msgId")))) {
                        String body = String.valueOf(m.get("body"));
                        javafx.scene.input.Clipboard clipboard = javafx.scene.input.Clipboard.getSystemClipboard();
                        javafx.scene.input.ClipboardContent content = new javafx.scene.input.ClipboardContent();
                        content.putString(body);
                        clipboard.setContent(content);
                        bottomStatusBar.setText("已复制消息内容 (" + body.length() + " 字符)");
                        break;
                    }
                }
            }
        });
        msgCtxMenu.getItems().addAll(copyMsgIdItem, copyMsgBodyItem);
        msgList.setContextMenu(msgCtxMenu);

        // 格式切换监听 — 重新渲染当前选中消息
        fmtBox.valueProperty().addListener((obs, oldFmt, newFmt) -> {
            String selectedId = msgList.getSelectionModel().getSelectedItem();
            if (selectedId != null) {
                for (Map<String,Object> m : msgData) {
                    if (selectedId.equals(String.valueOf(m.get("msgId")))) {
                        showMsg(m, jsonArea, newFmt, m1, m2, m3, m4);
                        break;
                    }
                }
            }
        });

        // 复制按钮 — 复制详情区内容
        copyBtn.setOnAction(ev -> {
            String text = jsonArea.getText();
            if (text != null && !text.isEmpty()) {
                javafx.scene.input.Clipboard clipboard = javafx.scene.input.Clipboard.getSystemClipboard();
                javafx.scene.input.ClipboardContent content = new javafx.scene.input.ClipboardContent();
                content.putString(text);
                clipboard.setContent(content);
                bottomStatusBar.setText("已复制内容到剪贴板");
            }
        });

        split.getItems().addAll(listStack, detailBox);
        VBox.setVgrow(split, Priority.ALWAYS); box.getChildren().add(split);

        // ─── 视图切换按钮动作 ────────────
        viewToggle.setOnAction(ev -> {
            isTableMode[0] = !isTableMode[0];
            if (isTableMode[0]) {
                msgList.setVisible(false); msgList.setManaged(false);
                msgTable.setVisible(true); msgTable.setManaged(true);
                viewToggle.setText("\u2500 列表");
                // 表格模式下不再显示详情区 SplitPane 改为全宽表格
                split.getItems().setAll(listStack);
            } else {
                msgTable.setVisible(false); msgTable.setManaged(false);
                msgList.setVisible(true); msgList.setManaged(true);
                viewToggle.setText("\u2500 表格");
                split.getItems().setAll(listStack, detailBox);
            }
        });

        // ─── 表格选中行 → 详情 ────────────
        msgTable.getSelectionModel().selectedItemProperty().addListener((obs, ov, row) -> {
            if (row != null) {
                showMsg(row, jsonArea, fmtBox.getValue(), m1, m2, m3, m4);
            }
        });

        // ─── 表格右键菜单 → 复制单元格 ──
        ContextMenu tableCtxMenu = new ContextMenu();
        MenuItem copyCellItem = new MenuItem("复制单元格内容");
        MenuItem copyRowIdItem = new MenuItem("复制 OffsetMsgId(用于按ID查询)");
        MenuItem copyUniqKeyItem = new MenuItem("复制 UniqKey(客户端ID)");
        MenuItem copyRowBodyItem = new MenuItem("复制消息体");
        MenuItem copyRowAllItem = new MenuItem("复制整行(所有列)");
        tableCtxMenu.getItems().addAll(copyCellItem, copyRowIdItem, copyUniqKeyItem, copyRowBodyItem, copyRowAllItem);

        // 右键时记住鼠标所在的列名
        final String[] hoveredCol = {null};
        msgTable.setOnMousePressed(e -> {
            if (e.isSecondaryButtonDown()) {
                hoveredCol[0] = null;
                // 找到鼠标所在列
                for (TableColumn<Map<String,Object>,?> col : msgTable.getColumns()) {
                    if (col.isVisible()) {
                        double colStart = 0;
                        for (TableColumn<Map<String,Object>,?> c : msgTable.getColumns()) {
                            if (c == col) break;
                            if (c.isVisible()) colStart += c.getWidth();
                        }
                        double colEnd = colStart + col.getWidth();
                        if (e.getX() >= colStart && e.getX() < colEnd) {
                            hoveredCol[0] = col.getText();
                            break;
                        }
                    }
                }
            }
        });

        copyCellItem.setOnAction(ev -> {
            String colName = hoveredCol[0];
            Map<String,Object> row = msgTable.getSelectionModel().getSelectedItem();
            if (row != null && colName != null && row.containsKey(colName)) {
                javafx.scene.input.ClipboardContent cc = new javafx.scene.input.ClipboardContent(); cc.putString(String.valueOf(row.get(colName)));
                javafx.scene.input.Clipboard.getSystemClipboard().setContent(cc);
                bottomStatusBar.setText("已复制 " + colName + ": " + String.valueOf(row.get(colName)));
            }
        });
        copyRowIdItem.setOnAction(ev -> {
            Map<String,Object> row = msgTable.getSelectionModel().getSelectedItem();
            if (row != null && row.containsKey("msgId")) {
                javafx.scene.input.ClipboardContent cc = new javafx.scene.input.ClipboardContent(); cc.putString(String.valueOf(row.get("msgId")));
                javafx.scene.input.Clipboard.getSystemClipboard().setContent(cc);
                bottomStatusBar.setText("已复制 OffsetMsgId: " + String.valueOf(row.get("msgId")));
            }
        });
        copyUniqKeyItem.setOnAction(ev -> {
            Map<String,Object> row = msgTable.getSelectionModel().getSelectedItem();
            if (row != null && row.containsKey("uniqKey")) {
                javafx.scene.input.ClipboardContent cc = new javafx.scene.input.ClipboardContent(); cc.putString(String.valueOf(row.get("uniqKey")));
                javafx.scene.input.Clipboard.getSystemClipboard().setContent(cc);
                bottomStatusBar.setText("已复制 UniqKey: " + String.valueOf(row.get("uniqKey")));
            }
        });
        copyRowBodyItem.setOnAction(ev -> {
            Map<String,Object> row = msgTable.getSelectionModel().getSelectedItem();
            if (row != null && row.containsKey("body")) {
                javafx.scene.input.ClipboardContent cc = new javafx.scene.input.ClipboardContent(); cc.putString(String.valueOf(row.get("body")));
                javafx.scene.input.Clipboard.getSystemClipboard().setContent(cc);
                bottomStatusBar.setText("已复制消息体");
            }
        });
        copyRowAllItem.setOnAction(ev -> {
            Map<String,Object> row = msgTable.getSelectionModel().getSelectedItem();
            if (row != null) {
                StringBuilder sb = new StringBuilder();
                for (TableColumn<Map<String,Object>,?> col : msgTable.getColumns()) {
                    String key = col.getText();
                    if (row.containsKey(key)) sb.append(key).append(": ").append(String.valueOf(row.get(key))).append("\n");
                }
                javafx.scene.input.ClipboardContent cc = new javafx.scene.input.ClipboardContent(); cc.putString(sb.toString());
                javafx.scene.input.Clipboard.getSystemClipboard().setContent(cc);
                bottomStatusBar.setText("已复制整行所有列");
            }
        });
        msgTable.setContextMenu(tableCtxMenu);

        play.setOnAction(e -> {
            if (currentSelectedItem.isEmpty()) return;
            RadioButton selected = (RadioButton) rg.getSelectedToggle();
            if (selected == null) return;
            String mode = selected.getText();
            final int max = Integer.parseInt(maxBox.getValue());

            // ── Offset: 弹窗输入数字 ──
            if (mode.equals("Offset")) {
                TextInputDialog dlg = new TextInputDialog("0");
                styleDialog(dlg);
                dlg.setTitle("按 Offset 加载");
                dlg.setHeaderText("输入起始 Offset（数字）");
                dlg.setContentText("Offset:");
                dlg.getEditor().getStyleClass().add("text-input");
                Optional<String> result = dlg.showAndWait();
                if (!result.isPresent() || result.get().trim().isEmpty()) return;
                try { Long.parseLong(result.get().trim()); } catch (NumberFormatException nfe) {
                    bottomStatusBar.setText("Offset 必须是数字"); return;
                }
                final long offsetVal = Long.parseLong(result.get().trim());
                play.setDisable(true);
                loadData("消息(Offset)", () -> {
                    try {
                        List<Map<String,Object>> msgs = service.pullMessagesByOffset(currentSelectedItem, offsetVal, max);
                        msgData.clear(); msgData.addAll(msgs);
                        List<String> ids = new ArrayList<>();
                        for (Map<String,Object> m : msgs) ids.add(String.valueOf(m.get("msgId")));
                        Platform.runLater(() -> {
                            msgList.getItems().setAll(ids);
                            msgTable.getItems().setAll(msgs);
                            clearListSelection(msgList);
                            clearTableSelection(msgTable);
                            bottomStatusBar.setText("Offset " + offsetVal + " → 消息数: " + msgs.size());
                        });
                    } catch (Exception ex) {
                        Platform.runLater(() -> { msgList.getItems().clear(); msgTable.getItems().clear(); msgList.setPlaceholder(new Label("加载失败: " + ex.getMessage())); bottomStatusBar.setText("消息加载失败: " + ex.getMessage()); });
                    } finally { Platform.runLater(() -> play.setDisable(false)); }
                });
                return;
            }

            // ── 时间: 弹窗录入年月日时分秒 ──
            if (mode.equals("时间")) {
                Dialog<LocalDateTime> dlg = new Dialog<>();
                styleDialog(dlg);
                dlg.setTitle("按时间加载");
                dlg.setHeaderText("选择起始时间，加载该时间之后的消息");
                VBox dlgBox = new VBox(12); dlgBox.setPadding(new Insets(20));
                DatePicker datePicker = new DatePicker();
                datePicker.setValue(java.time.LocalDate.now());
                datePicker.setPromptText("选择日期");
                datePicker.getStyleClass().add("combo-box");
                HBox timeRow = new HBox(8); timeRow.setAlignment(Pos.CENTER_LEFT);
                Spinner<Integer> hourSpin = new Spinner<>(0, 23, 0);
                Spinner<Integer> minSpin = new Spinner<>(0, 59, 0);
                Spinner<Integer> secSpin = new Spinner<>(0, 59, 0);
                for (Spinner<Integer> sp : new Spinner[]{hourSpin, minSpin, secSpin}) {
                    sp.setEditable(true); sp.setPrefWidth(70); sp.getStyleClass().add("combo-box");
                }
                timeRow.getChildren().addAll(new Label("时"), hourSpin, new Label("分"), minSpin, new Label("秒"), secSpin);
                dlgBox.getChildren().addAll(new Label("日期:"), datePicker, new Label("时间:"), timeRow);
                dlg.getDialogPane().setContent(dlgBox);
                dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
                dlg.setResultConverter(btn -> {
                    if (btn == ButtonType.OK) {
                        java.time.LocalDate d = datePicker.getValue();
                        if (d == null) return null;
                        return d.atTime(hourSpin.getValue(), minSpin.getValue(), secSpin.getValue());
                    }
                    return null;
                });
                Optional<LocalDateTime> result = dlg.showAndWait();
                if (!result.isPresent() || result.get() == null) return;
                final long tsVal = result.get().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
                play.setDisable(true);
                loadData("消息(时间)", () -> {
                    try {
                        List<Map<String,Object>> msgs = service.pullMessagesByTimestamp(currentSelectedItem, tsVal, max);
                        msgData.clear(); msgData.addAll(msgs);
                        List<String> ids = new ArrayList<>();
                        for (Map<String,Object> m : msgs) ids.add(String.valueOf(m.get("msgId")));
                        Platform.runLater(() -> {
                            msgList.getItems().setAll(ids);
                            msgTable.getItems().setAll(msgs);
                            clearListSelection(msgList);
                            clearTableSelection(msgTable);
                            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                            bottomStatusBar.setText(sdf.format(new Date(tsVal)) + " → 消息数: " + msgs.size());
                        });
                    } catch (Exception ex) {
                        Platform.runLater(() -> { msgList.getItems().clear(); msgTable.getItems().clear(); msgList.setPlaceholder(new Label("加载失败: " + ex.getMessage())); bottomStatusBar.setText("消息加载失败: " + ex.getMessage()); });
                    } finally { Platform.runLater(() -> play.setDisable(false)); }
                });
                return;
            }

            // ── 消息ID: 弹窗输入文本 ──
            if (mode.equals("消息ID")) {
                TextInputDialog dlg = new TextInputDialog();
                styleDialog(dlg);
                dlg.setTitle("按消息ID加载");
                dlg.setHeaderText("支持 OffsetMsgId 和 UniqueKey 两种格式");
                dlg.setContentText("消息ID:");
                dlg.getEditor().getStyleClass().add("text-input");
                Optional<String> result = dlg.showAndWait();
                if (!result.isPresent() || result.get().trim().isEmpty()) return;
                final String msgId = result.get().trim();
                play.setDisable(true);
                loadData("消息(ID)", () -> {
                    try {
                        // 直接用当前选中的 topic 查找，admin.viewMessage 支持两种ID格式(msgId和offsetMsgId)
                        Map<String,Object> found = service.viewMessage(currentSelectedItem, msgId);
                        if (found != null && !found.isEmpty()) {
                            msgData.clear(); msgData.addAll(Collections.singletonList(found));
                            Platform.runLater(() -> {
                                msgList.getItems().setAll(msgId);
                                msgTable.getItems().setAll(msgData);
                                clearListSelection(msgList);
                                clearTableSelection(msgTable);
                                bottomStatusBar.setText("找到消息: " + msgId);
                            });
                        } else {
                            Platform.runLater(() -> {
                                msgList.getItems().clear();
                                msgTable.getItems().clear();
                                msgList.setPlaceholder(new Label("未找到消息: " + msgId));
                                bottomStatusBar.setText("未找到消息");
                            });
                        }
                    } catch (Exception ex) {
                        Platform.runLater(() -> { msgList.getItems().clear(); msgTable.getItems().clear(); msgList.setPlaceholder(new Label("查找失败: " + ex.getMessage())); bottomStatusBar.setText("查找失败: " + ex.getMessage()); });
                    } finally { Platform.runLater(() -> play.setDisable(false)); }
                });
                return;
            }

            // ── 消息Key: 弹窗输入文本 ──
            if (mode.equals("消息Key")) {
                TextInputDialog dlg = new TextInputDialog();
                styleDialog(dlg);
                dlg.setTitle("按消息Key加载");
                dlg.setHeaderText("输入生产者设置的 Keys 字段值(非 UniqueKey)");
                dlg.setContentText("消息Key:");
                dlg.getEditor().getStyleClass().add("text-input");
                Optional<String> result = dlg.showAndWait();
                if (!result.isPresent() || result.get().trim().isEmpty()) return;
                final String msgKey = result.get().trim();
                play.setDisable(true);
                loadData("消息(Key)", () -> {
                    try {
                        List<Map<String,Object>> msgs = service.queryMessagesByKey(currentSelectedItem, msgKey);
                        msgData.clear(); msgData.addAll(msgs);
                        List<String> ids = new ArrayList<>();
                        for (Map<String,Object> m : msgs) ids.add(String.valueOf(m.get("msgId")));
                        Platform.runLater(() -> {
                            msgList.getItems().setAll(ids);
                            msgTable.getItems().setAll(msgs);
                            clearListSelection(msgList);
                            clearTableSelection(msgTable);
                            bottomStatusBar.setText("Key " + msgKey + " → 消息数: " + msgs.size());
                        });
                    } catch (Exception ex) {
                        Platform.runLater(() -> { msgList.getItems().clear(); msgTable.getItems().clear(); msgList.setPlaceholder(new Label("查找失败: " + ex.getMessage())); bottomStatusBar.setText("查找失败: " + ex.getMessage()); });
                    } finally { Platform.runLater(() -> play.setDisable(false)); }
                });
                return;
            }

            // ── 最早 / 最新: 直接拉取 ──
            boolean earliest = mode.equals("最早");
            play.setDisable(true);
            bottomStatusBar.setText("正在拉取消息...");
            loadData("消息", () -> {
                try {
                    List<Map<String,Object>> msgs = service.pullMessages(currentSelectedItem, max, earliest);
                    msgData.clear(); msgData.addAll(msgs);
                    List<String> ids = new ArrayList<>();
                    for (Map<String,Object> m : msgs) ids.add(String.valueOf(m.get("msgId")));
                    Platform.runLater(() -> {
                        msgList.getItems().setAll(ids);
                        msgTable.getItems().setAll(msgs);
                        clearListSelection(msgList);
                        clearTableSelection(msgTable);
                        bottomStatusBar.setText(mode + " → 消息数: " + msgs.size());
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        msgList.getItems().clear();
                        msgTable.getItems().clear();
                        msgList.setPlaceholder(new Label("加载失败: " + ex.getMessage()));
                        bottomStatusBar.setText("消息加载失败: " + ex.getMessage());
                    });
                } finally {
                    // 无论成功失败，必须恢复按钮
                    Platform.runLater(() -> play.setDisable(false));
                }
            });
        });
        clear.setOnAction(e -> { msgList.getItems().clear(); msgTable.getItems().clear(); msgData.clear(); jsonArea.clear(); });
        msgList.getSelectionModel().selectedItemProperty().addListener((o,ov,v) -> { if (v != null) for (Map<String,Object> m : msgData) if (v.equals(String.valueOf(m.get("msgId")))) { showMsg(m, jsonArea, fmtBox.getValue(), m1,m2,m3,m4); break; } });

        tab.setContent(box);
        return tab;
    }

    private void showMsg(Map<String,Object> msg, TextArea area, String fmt, Label m1, Label m2, Label m3, Label m4) {
        String body = String.valueOf(msg.get("body"));
        switch (fmt) {
            case "RAW":
                area.setText(body);
                break;
            case "XML":
                try {
                    // 尝试格式化 XML
                    javax.xml.parsers.DocumentBuilderFactory dbf = javax.xml.parsers.DocumentBuilderFactory.newInstance();
                    dbf.setExpandEntityReferences(false);
                    javax.xml.parsers.DocumentBuilder db = dbf.newDocumentBuilder();
                    org.w3c.dom.Document doc = db.parse(new org.xml.sax.InputSource(new java.io.StringReader(body)));
                    javax.xml.transform.Transformer transformer = javax.xml.transform.TransformerFactory.newInstance().newTransformer();
                    transformer.setOutputProperty(javax.xml.transform.OutputKeys.INDENT, "yes");
                    transformer.setOutputProperty(javax.xml.transform.OutputKeys.ENCODING, "UTF-8");
                    transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
                    java.io.StringWriter sw = new java.io.StringWriter();
                    transformer.transform(new javax.xml.transform.dom.DOMSource(doc), new javax.xml.transform.stream.StreamResult(sw));
                    area.setText(sw.toString());
                } catch (Exception e) { area.setText(body); }
                break;
            case "HEX":
                try {
                    byte[] bytes = body.getBytes("UTF-8");
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < bytes.length; i++) {
                        if (i > 0 && i % 16 == 0) sb.append("\n");
                        else if (i > 0 && i % 8 == 0) sb.append("  ");
                        else if (i > 0) sb.append(" ");
                        sb.append(String.format("%02X", bytes[i] & 0xFF));
                    }
                    area.setText(sb.toString());
                } catch (Exception e) { area.setText(body); }
                break;
            default: // JSON
                try { area.setText(com.alibaba.fastjson.JSON.toJSONString(com.alibaba.fastjson.JSON.parseObject(body), true)); } catch (Exception e) { area.setText(body); }
                break;
        }
        m1.setText("Broker: " + msg.get("brokerName"));
        m2.setText("QueueId: " + msg.get("queueId"));
        m3.setText("Offset: " + msg.get("queueOffset"));
        Object tsObj = msg.get("storeTimestamp");
        m4.setText("时间: " + (tsObj instanceof Long ? new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date((long)tsObj)) : tsObj));
    }

    // ════════════════════════════════════════════════════════════════
    // 发送消息对话框
    // ════════════════════════════════════════════════════════════════

    /** 给 Dialog 加载 CSS 和 initOwner，确保弹窗正确显示 */
    private void styleDialog(Dialog<?> dlg) {
        dlg.initOwner(primaryStage);
        if (cssUrl != null) dlg.getDialogPane().getStylesheets().add(cssUrl);
    }

    private void showSendMessageDialog() {
        Dialog<Map<String,String>> dlg = new Dialog<>();
        styleDialog(dlg);
        dlg.setTitle("发送消息");
        dlg.setHeaderText("向 Topic 发送消息");

        VBox form = new VBox(12); form.setPadding(new Insets(20));

        HBox topicRow = new HBox(10); topicRow.setAlignment(Pos.CENTER_LEFT);
        topicRow.getChildren().add(new Label("Topic:") {{ setStyle("-fx-text-fill: #475569; -fx-pref-width: 70; -fx-font-weight: 500;"); }});
        ComboBox<String> topicBox = new ComboBox<>(); topicBox.getItems().addAll(leftList.getItems()); topicBox.getStyleClass().add("combo-box"); topicBox.setPrefWidth(340);
        if (currentSelectedItem != null && !currentSelectedItem.isEmpty()) topicBox.setValue(currentSelectedItem);
        topicRow.getChildren().add(topicBox); form.getChildren().add(topicRow);

        HBox tagRow = new HBox(10); tagRow.setAlignment(Pos.CENTER_LEFT);
        tagRow.getChildren().add(new Label("Tag:") {{ setStyle("-fx-text-fill: #475569; -fx-pref-width: 70; -fx-font-weight: 500;"); }});
        TextField tagField = new TextField(); tagField.getStyleClass().add("text-input"); tagField.setPrefWidth(340); tagField.setPromptText("可选");
        tagRow.getChildren().add(tagField); form.getChildren().add(tagRow);

        HBox keyRow = new HBox(10); keyRow.setAlignment(Pos.CENTER_LEFT);
        keyRow.getChildren().add(new Label("Keys:") {{ setStyle("-fx-text-fill: #475569; -fx-pref-width: 70; -fx-font-weight: 500;"); }});
        TextField keyField = new TextField(); keyField.getStyleClass().add("text-input"); keyField.setPrefWidth(340); keyField.setPromptText("可选");
        keyRow.getChildren().add(keyField); form.getChildren().add(keyRow);

        form.getChildren().add(new Label("消息内容:") {{ setStyle("-fx-text-fill: #475569; -fx-font-weight: 500;"); }});
        TextArea bodyArea = new TextArea(); bodyArea.setPrefRowCount(6); bodyArea.getStyleClass().add("text-input"); bodyArea.setPromptText("{\"key\":\"value\"}");
        form.getChildren().add(bodyArea);

        dlg.getDialogPane().setContent(form);
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dlg.setResultConverter(btn -> {
            if (btn == ButtonType.OK) {
                Map<String,String> r = new LinkedHashMap<>();
                r.put("topic", topicBox.getValue());
                r.put("tag", tagField.getText());
                r.put("keys", keyField.getText());
                r.put("body", bodyArea.getText());
                return r;
            }
            return null;
        });

        java.util.Optional<Map<String,String>> result = dlg.showAndWait();
        result.ifPresent(r -> {
            if (r.get("topic") == null || r.get("topic").isEmpty()) return;
            loadData("发送消息", () -> {
                service.sendMessage("", "rocketmq_manager_producer", r.get("topic"), r.get("tag"), r.get("keys"), r.get("body"));
                Platform.runLater(() -> { bottomStatusBar.setGraphic(svgIcon(IC_CHECK, 14, S_SUCCESS)); bottomStatusBar.setText("消息已发送到 " + r.get("topic")); });
            });
        });
    }

    // ════════════════════════════════════════════════════════════════
    // 连接 / 断开
    // ════════════════════════════════════════════════════════════════

    private void doConnect() {
        final String ns = connNamesrvField.getText().trim();
        if (ns.isEmpty()) { statusErr(connStatusLabel, "请输入 NameServer 地址"); return; }
        connectBtn.setDisable(true); statusWait(connStatusLabel, "连接中...");
        // 构建完整连接配置
        final ConnectionConfig config = new ConnectionConfig(connNameField.getText().trim(), ns);
        config.setAuthEnabled(authCheckBox.isSelected());
        config.setAccessKey(accessKeyField.getText());
        config.setSecretKey(secretKeyField.getText());
        config.setUseTLS(tlsCheckBox.isSelected());
        config.setNsConfigEnabled(nsConfigCheckBox.isSelected());
        Map<String, String> kvMap = new LinkedHashMap<>();
        for (Map.Entry<String, TextField> e : kvValueFields.entrySet()) kvMap.put(e.getKey(), e.getValue().getText());
        config.setKvConfig(kvMap);
        // 保存配置（如果收藏夹中已存在则更新，不存在则添加）
        final String entry = config.getName().isEmpty() ? ns : config.getName() + " (" + ns + ")";
        connectionConfigs.put(entry, config);
        if (!favorites.contains(entry)) { favorites.add(entry); }
        saveFavorites();

        new Thread(() -> { try {
            service.connect(config);
            Platform.runLater(() -> {
                statusOk(connStatusLabel, "已连接"); connectBtn.setDisable(false);
                String connName = connNameField.getText().trim();
                connSelector.getItems().setAll(favorites);
                connSelector.setValue(entry);
                showContentPage(); showDashboard();
            });
        } catch (Exception e) { Platform.runLater(() -> { statusErr(connStatusLabel, e.getMessage()); connectBtn.setDisable(false); }); } }, "connect").start();
    }

    private void doDisconnect() { service.disconnect(); currentSelectedItem = ""; showConnectionPage(); }

    // ════════════════════════════════════════════════════════════════
    // 辅助方法
    // ════════════════════════════════════════════════════════════════

    private void loadData(String name, Task t) {
        new Thread(() -> { try { t.run(); } catch (Exception e) { Platform.runLater(() -> { bottomStatusBar.setGraphic(svgIcon(IC_X_CIRCLE, 14, S_ERROR)); bottomStatusBar.setText(name + " 失败: " + e.getMessage()); }); } }, "load-"+name).start();
    }

    private HBox formField(String label, TextField field) {
        HBox r = new HBox(8); r.setAlignment(Pos.CENTER_LEFT);
        r.getChildren().addAll(new Label(label) {{ getStyleClass().add("form-label"); }}, field);
        return r;
    }

    @Override public void stop() {
        try { service.disconnect(); }
        catch (Throwable t) { /* 关闭时忽略所有异常，避免 JVM 崩溃 */ }
    }
    public static void launchApp(String[] args) { launch(args); }

    // ════════════════════════════════════════════════════════════════
    // 持久化
    // ════════════════════════════════════════════════════════════════

    private static final String FAV_FILE = System.getProperty("user.home") + "/.rocketmq-manager/favorites.json";

    /** 从当前表单状态构建 ConnectionConfig 并存储到 connectionConfigs */
    private void saveConnectionConfig(String entry) {
        ConnectionConfig cfg = new ConnectionConfig(connNameField.getText().trim(), connNamesrvField.getText().trim());
        cfg.setAuthEnabled(authCheckBox.isSelected());
        cfg.setAccessKey(accessKeyField.getText());
        cfg.setSecretKey(secretKeyField.getText());
        cfg.setUseTLS(tlsCheckBox.isSelected());
        cfg.setNsConfigEnabled(nsConfigCheckBox.isSelected());
        Map<String, String> kvMap = new LinkedHashMap<>();
        for (Map.Entry<String, TextField> e : kvValueFields.entrySet()) {
            kvMap.put(e.getKey(), e.getValue().getText());
        }
        cfg.setKvConfig(kvMap);
        connectionConfigs.put(entry, cfg);
    }

    private void saveFavorites() {
        try {
            java.io.File dir = new java.io.File(FAV_FILE).getParentFile();
            if (!dir.exists()) dir.mkdirs();
            java.util.List<java.util.Map<String,Object>> list = new java.util.ArrayList<>();
            for (String fav : favorites) {
                ConnectionConfig cfg = connectionConfigs.get(fav);
                java.util.Map<String,Object> m = new java.util.LinkedHashMap<>();
                if (cfg != null) {
                    m.put("name", cfg.getName());
                    m.put("nameServer", cfg.getNameServer());
                    m.put("authEnabled", cfg.isAuthEnabled());
                    m.put("accessKey", cfg.getAccessKey());
                    m.put("secretKey", cfg.getSecretKey());
                    m.put("useTLS", cfg.isUseTLS());
                    m.put("nsConfigEnabled", cfg.isNsConfigEnabled());
                    m.put("kvConfig", cfg.getKvConfig());
                } else {
                    String[] ps = fav.split("\\(");
                    if (ps.length >= 2) {
                        m.put("name", ps[0].trim());
                        m.put("nameServer", ps[1].replace(")","").trim());
                    }
                }
                list.add(m);
            }
            java.nio.file.Files.write(new java.io.File(FAV_FILE).toPath(),
                com.alibaba.fastjson.JSON.toJSONString(list, true).getBytes("UTF-8"));
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void loadFavorites() {
        try {
            java.io.File f = new java.io.File(FAV_FILE);
            if (!f.exists()) return;
            String json = new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8");
            java.util.List<com.alibaba.fastjson.JSONObject> list = com.alibaba.fastjson.JSON.parseArray(json, com.alibaba.fastjson.JSONObject.class);
            for (com.alibaba.fastjson.JSONObject o : list) {
                String name = o.getString("name");
                String ns = o.getString("nameServer");
                if (name != null && ns != null) {
                    String entry = name + " (" + ns + ")";
                    favorites.add(entry);
                    // 恢复完整配置
                    ConnectionConfig cfg = new ConnectionConfig(name, ns);
                    cfg.setAuthEnabled(o.getBooleanValue("authEnabled"));
                    cfg.setAccessKey(o.getString("accessKey"));
                    cfg.setSecretKey(o.getString("secretKey"));
                    cfg.setUseTLS(o.getBooleanValue("useTLS"));
                    cfg.setNsConfigEnabled(o.getBooleanValue("nsConfigEnabled"));
                    com.alibaba.fastjson.JSONObject kv = o.getJSONObject("kvConfig");
                    if (kv != null) {
                        Map<String, String> kvMap = new LinkedHashMap<>();
                        for (String k : kv.keySet()) kvMap.put(k, kv.getString(k));
                        cfg.setKvConfig(kvMap);
                    }
                    connectionConfigs.put(entry, cfg);
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ── 列表面板宽度持久化 ──────────────────────────────
    private static final String LIST_W_FILE = System.getProperty("user.home") + "/.rocketmq-manager/listpanel-width.txt";

    private double loadListPanelWidth() {
        try {
            java.io.File f = new java.io.File(LIST_W_FILE);
            if (f.exists()) {
                String s = new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8").trim();
                double w = Double.parseDouble(s);
                if (w >= 320 && w <= 600) return w;
                // 旧版本可能保存了 < 320 的值，迁移到默认宽度
            }
        } catch (Exception ignored) {}
        return 340; // 默认宽度（保证刷新按钮+勾选框完整显示）
    }

    private void saveListPanelWidth(double width) {
        try {
            java.io.File dir = new java.io.File(LIST_W_FILE).getParentFile();
            if (!dir.exists()) dir.mkdirs();
            java.nio.file.Files.write(new java.io.File(LIST_W_FILE).toPath(),
                String.valueOf((int) width).getBytes("UTF-8"));
        } catch (Exception ignored) {}
    }

    private void resetFormToDefault() {
        connNameField.setText("未命名");
        connNamesrvField.setText("127.0.0.1:9876");
        accessKeyField.clear();
        secretKeyField.clear();
        authCheckBox.setSelected(false);
        tlsCheckBox.setSelected(false);
        nsConfigCheckBox.setSelected(false);
    }
}
