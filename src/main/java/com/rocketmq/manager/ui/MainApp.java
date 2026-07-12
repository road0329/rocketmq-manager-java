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
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import java.text.SimpleDateFormat;
import java.util.*;

public class MainApp extends Application {

    private RocketMQService service = new RocketMQService();
    private Stage primaryStage;

    // 颜色
    private static final String C_ACCENT  = "#e05c2a";
    private static final String C_BG      = "#f5f6f8";
    private static final String C_WHITE   = "#ffffff";
    private static final String C_BORDER  = "#e4e6eb";
    private static final String C_TEXT    = "#1d2129";
    private static final String C_TEXT_2  = "#4e5969";
    private static final String C_TEXT_3  = "#86909c";

    // 连接页
    private ListView<String> favoritesList = new ListView<>();
    private TextField connNameField = new TextField();
    private TextField connNamesrvField = new TextField();
    private TextField accessKeyField = new TextField();
    private TextField secretKeyField = new PasswordField();
    private CheckBox authCheckBox = new CheckBox("认证");
    private CheckBox tlsCheckBox = new CheckBox("TLS");
    private Label connStatusLabel = new Label();
    private Button connectBtn = new Button("连接");

    // 主界面
    private BorderPane mainLayout;
    private VBox connectionPage, contentPage;
    private ToggleButton navBrokerBtn, navTopicBtn, navConsumerBtn, navTraceBtn;
    private ListView<String> leftList = new ListView<>();
    private Label leftListTitle = new Label();
    private TabPane detailTabs = new TabPane();
    private Label bottomStatusBar = new Label();
    private Label topConnLabel;
    private ObservableList<String> favorites = FXCollections.observableArrayList();
    private CheckBox nsConfigCheckBox = new CheckBox("NameServer Config");
    private VBox kvConfigPanelRef;  // 右栏引用，用于显示/隐藏
    private HBox connThreeLayout;   // 三栏布局引用
    // 底部过滤复选框
    private CheckBox filterSystem = new CheckBox("SYSTEM");
    private CheckBox filterRetry = new CheckBox("RETRY");
    private CheckBox filterDlq = new CheckBox("DLQ");
    // KV 配置值字段引用
    private Map<String, TextField> kvValueFields = new HashMap<>();
    // 所有 topic 原始列表
    private List<String> allTopics = new ArrayList<>();
    private String currentSelectedItem = "";
    private String currentView = "";

    @FunctionalInterface interface Task { void run() throws Exception; }

    // ═══ CSS ═══
    private static final String CSS = String.join("\n",
        ".root { -fx-font-family: 'Arial Unicode MS','PingFang SC',sans-serif; -fx-font-size: 13px; }",
        ".brand-bar { -fx-background-color: #25262e; -fx-pref-height: 52px; -fx-padding: 0 18px; -fx-alignment: CENTER_LEFT; }",
        ".brand-title { -fx-text-fill: white; -fx-font-size: 16px; -fx-font-weight: bold; }",
        ".top-bar-dark { -fx-background-color: #25262e; -fx-pref-height: 42px; -fx-alignment: CENTER_LEFT; -fx-padding: 0 12px; }",
        ".conn-tab { -fx-background-color: #e05c2a; -fx-text-fill: white; -fx-font-size: 13px; -fx-padding: 8px 20px; }",
        ".btn-disconnect { -fx-background-color: transparent; -fx-text-fill: #aaa; -fx-cursor: hand; -fx-border-color: #444; -fx-border-radius: 5; -fx-border-width: 1; -fx-padding: 5px 16px; -fx-font-size: 12px; }",
        ".btn-disconnect:hover { -fx-background-color: #3a3b45; -fx-text-fill: #ddd; }",
        // 导航栏 - 大图标
        ".icon-sidebar { -fx-background-color: #2d2e38; -fx-pref-width: 96px; -fx-padding: 18px 6px; -fx-alignment: TOP_CENTER; -fx-spacing: 8px; }",
        ".nav-icon { -fx-background-color: transparent; -fx-cursor: hand; -fx-background-radius: 12; -fx-border-width: 0; -fx-pref-width: 84px; -fx-pref-height: 84px; -fx-alignment: CENTER; }",
        ".nav-icon:hover { -fx-background-color: #3a3b48; }",
        ".nav-icon:selected { -fx-background-color: #e05c2a; }",
        ".nav-icon-label { -fx-font-size: 11px; -fx-text-alignment: CENTER; -fx-alignment: CENTER; }",
        // 列表
        ".fav-list, .left-list { -fx-background-color: transparent; -fx-cell-size: 38px; -fx-font-size: 13px; }",
        ".fav-list .list-cell, .left-list .list-cell { -fx-background-color: transparent; -fx-text-fill: #1d2129; -fx-padding: 6px 14px; -fx-cursor: hand; }",
        ".fav-list .list-cell:hover, .left-list .list-cell:hover { -fx-background-color: #f2f3f5; }",
        ".fav-list .list-cell:selected, .left-list .list-cell:selected { -fx-background-color: #fff7e8; -fx-text-fill: #e05c2a; -fx-font-weight: bold; }",
        ".panel-header { -fx-text-fill: #1d2129; -fx-font-size: 14px; -fx-font-weight: bold; -fx-padding: 16px 16px 10px 16px; }",
        // 输入
        ".text-input { -fx-background-color: white; -fx-text-fill: #1d2129; -fx-border-color: #e4e6eb; -fx-border-width: 1; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 8px 12px; -fx-font-size: 13px; -fx-pref-height: 36px; }",
        ".text-input:focused { -fx-border-color: #e05c2a; }",
        ".text-input:disabled { -fx-background-color: #f7f8fa; -fx-text-fill: #c9cdd4; }",
        ".search-input { -fx-background-color: #f5f6f8; -fx-text-fill: #1d2129; -fx-border-color: transparent; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 7px 12px; -fx-font-size: 12px; -fx-pref-height: 32px; }",
        ".search-input:focused { -fx-background-color: white; -fx-border-color: #e05c2a; }",
        ".form-label { -fx-text-fill: #4e5969; -fx-font-size: 12px; -fx-pref-width: 80px; -fx-alignment: CENTER_LEFT; }",
        // 按钮
        ".btn-primary { -fx-background-color: #e05c2a; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 6; -fx-border-width: 0; -fx-padding: 9px 40px; -fx-cursor: hand; -fx-pref-height: 38px; -fx-font-size: 13px; }",
        ".btn-primary:hover { -fx-background-color: #f06630; }",
        ".btn-primary:disabled { -fx-background-color: #f7b498; }",
        ".btn-secondary { -fx-background-color: white; -fx-text-fill: #4e5969; -fx-border-color: #e4e6eb; -fx-border-width: 1; -fx-background-radius: 6; -fx-padding: 9px 30px; -fx-cursor: hand; -fx-pref-height: 38px; -fx-font-size: 13px; }",
        ".btn-secondary:hover { -fx-background-color: #f2f3f5; }",
        ".btn-ghost { -fx-background-color: transparent; -fx-text-fill: #4e5969; -fx-cursor: hand; -fx-background-radius: 5; -fx-padding: 6px 14px; -fx-font-size: 12px; -fx-border-width: 0; }",
        ".btn-ghost:hover { -fx-background-color: #f2f3f5; }",
        ".btn-icon { -fx-background-color: transparent; -fx-text-fill: #86909c; -fx-cursor: hand; -fx-background-radius: 6; -fx-border-color: #e4e6eb; -fx-border-width: 1; -fx-border-radius: 6; -fx-min-width: 32px; -fx-min-height: 32px; -fx-font-size: 15px; }",
        ".btn-icon:hover { -fx-background-color: #f2f3f5; }",
        ".btn-tool { -fx-background-color: white; -fx-text-fill: #4e5969; -fx-cursor: hand; -fx-background-radius: 5; -fx-border-color: #e4e6eb; -fx-border-width: 1; -fx-border-radius: 5; -fx-min-width: 34px; -fx-min-height: 30px; -fx-font-size: 14px; -fx-padding: 2px 8px; }",
        ".btn-tool:hover { -fx-background-color: #f2f3f5; }",
        // 复选框
        ".check-box { -fx-text-fill: #4e5969; -fx-font-size: 13px; }",
        ".check-box .box { -fx-border-color: #c9cdd4; -fx-border-radius: 3; -fx-background-radius: 3; -fx-background-color: white; }",
        ".check-box:selected .box { -fx-background-color: #e05c2a; -fx-border-color: #e05c2a; }",
        ".check-filter { -fx-text-fill: #4e5969; -fx-font-size: 11px; }",
        ".check-filter .box { -fx-border-color: #c9cdd4; -fx-border-radius: 3; }",
        ".check-filter:selected .box { -fx-background-color: #165dff; -fx-border-color: #165dff; }",
        // Tab
        ".detail-tabs { -fx-background-color: white; }",
        ".detail-tabs .tab-header-area { -fx-background-color: #fafbfc; -fx-border-color: #e4e6eb; -fx-border-width: 0 0 1 0; }",
        ".detail-tabs .tab-header-background { -fx-background-color: transparent; }",
        ".detail-tabs .tab { -fx-background-color: transparent; -fx-padding: 10px 18px; -fx-cursor: hand; }",
        ".detail-tabs .tab-label { -fx-text-fill: #4e5969; -fx-font-size: 13px; }",
        ".detail-tabs .tab:selected .tab-label { -fx-text-fill: #e05c2a; -fx-font-weight: bold; }",
        ".detail-tabs .tab:hover { -fx-background-color: #f2f3f5; }",
        // 表格
        ".table-view { -fx-background-color: white; -fx-border-color: transparent; -fx-table-cell-border-color: #f0f1f3; }",
        ".table-view .column-header { -fx-background-color: #fafbfc; -fx-border-color: #e4e6eb; -fx-border-width: 0 0 1 0; -fx-pref-height: 40px; }",
        ".table-view .column-header .label { -fx-text-fill: #4e5969; -fx-font-size: 12px; -fx-font-weight: bold; -fx-alignment: CENTER-LEFT; -fx-padding: 0 14px; }",
        ".table-view .table-row-cell { -fx-cell-size: 38px; -fx-text-fill: #1d2129; -fx-font-size: 13px; }",
        ".table-view .table-row-cell:odd { -fx-background-color: #fafbfc; }",
        ".table-view .table-row-cell:selected { -fx-background-color: #fff7e8; }",
        ".table-view .table-cell { -fx-padding: 0 14px; -fx-alignment: CENTER-LEFT; }",
        ".table-view .placeholder .label { -fx-text-fill: #c9cdd4; -fx-font-size: 13px; }",
        // 状态栏
        ".status-bar { -fx-background-color: #fafbfc; -fx-text-fill: #86909c; -fx-padding: 6px 16px; -fx-font-size: 11px; -fx-pref-height: 32px; -fx-border-color: #e4e6eb; -fx-border-width: 1 0 0 0; -fx-alignment: CENTER_LEFT; }",
        // KV
        ".kv-row { -fx-border-color: #f0f1f3; -fx-border-width: 0 0 1 0; -fx-pref-height: 34px; -fx-alignment: CENTER_LEFT; }",
        ".kv-row:hover { -fx-background-color: #fafffe; }",
        ".kv-key { -fx-text-fill: #1d2129; -fx-font-size: 12px; -fx-padding: 0 16px; }",
        ".kv-val { -fx-text-fill: #165dff; -fx-font-size: 12px; -fx-alignment: CENTER_RIGHT; -fx-padding: 0 16px; }",
        // 工具栏
        ".detail-toolbar { -fx-background-color: #fafbfc; -fx-border-color: #e4e6eb; -fx-border-width: 0 0 1 0; -fx-padding: 8px 12px; -fx-alignment: CENTER_LEFT; -fx-spacing: 8px; }",
        // 消息
        ".msg-list { -fx-background-color: white; -fx-cell-size: 32px; -fx-font-size: 12px; }",
        ".msg-list .list-cell { -fx-background-color: transparent; -fx-text-fill: #4e5969; -fx-padding: 5px 14px; -fx-cursor: hand; }",
        ".msg-list .list-cell:hover { -fx-background-color: #f2f3f5; }",
        ".msg-list .list-cell:selected { -fx-background-color: #fff7e8; -fx-text-fill: #e05c2a; }",
        ".radio-btn { -fx-text-fill: #4e5969; -fx-font-size: 12px; }",
        ".radio-btn .radio { -fx-border-color: #c9cdd4; }",
        ".radio-btn:selected .radio { -fx-background-color: #e05c2a; -fx-border-color: #e05c2a; }",
        ".combo-box { -fx-font-size: 12px; -fx-background-color: white; -fx-border-color: #e4e6eb; -fx-border-radius: 4; -fx-background-radius: 4; }",
        ".status-ok { -fx-text-fill: #00b42a; }",
        ".status-err { -fx-text-fill: #f53f3f; }",
        ".status-wait { -fx-text-fill: #ff7d00; }",
        ".meta-bar { -fx-background-color: #fafbfc; -fx-border-color: #e4e6eb; -fx-border-width: 1 0 0 0; -fx-padding: 6px 12px; -fx-alignment: CENTER_LEFT; -fx-spacing: 16px; }",
        ".meta-label { -fx-text-fill: #86909c; -fx-font-size: 11px; }",
        // 滚动条
        ".scroll-bar:vertical { -fx-background-color: transparent; -fx-pref-width: 6px; }",
        ".scroll-bar:vertical .thumb { -fx-background-color: #c9cdd4; -fx-background-radius: 3; }",
        ".scroll-bar:vertical .thumb:hover { -fx-background-color: #86909c; }",
        ".scroll-bar:vertical .track { -fx-background-color: transparent; }",
        ".scroll-bar:vertical .increment-button, .scroll-bar:vertical .decrement-button { -fx-pref-height: 0; -fx-opacity: 0; }"
    );

    // ═══ 启动 ═══
    @Override
    public void start(Stage stage) {
        try { Font.loadFont("file:///Library/Fonts/Arial%20Unicode.ttf", 13); } catch (Exception ignored) {}
        this.primaryStage = stage;
        stage.setTitle("RocketMQ 管理工具");
        stage.setWidth(1440); stage.setHeight(900);
        stage.setMinWidth(1100); stage.setMinHeight(700);
        stage.setAlwaysOnTop(true); stage.setX(50); stage.setY(50);

        buildConnectionPage();
        buildContentPage();
        mainLayout = new BorderPane();
        showConnectionPage();

        Scene scene = new Scene(mainLayout);
        scene.getStylesheets().add("data:text/css;base64," + java.util.Base64.getEncoder().encodeToString(CSS.getBytes()));
        stage.setScene(scene);
        stage.show();
        stage.toFront(); stage.requestFocus();

        // 加载持久化收藏夹
        loadFavorites();
        favoritesList.setItems(favorites);
        // 默认表单值
        resetFormToDefault();
    }

    private void showConnectionPage() { mainLayout.setCenter(connectionPage); }
    private void showContentPage() { mainLayout.setCenter(contentPage); }

    // ═══ 连接页面 ═══
    private void buildConnectionPage() {
        connectionPage = new VBox();
        HBox topBar = new HBox(10); topBar.getStyleClass().add("brand-bar");
        topBar.getChildren().addAll(new Label("\uD83D\uDE80"), new Label("RocketMQ 管理工具") {{ getStyleClass().add("brand-title"); }});
        connectionPage.getChildren().add(topBar);

        connThreeLayout = new HBox(); connThreeLayout.setStyle("-fx-background-color: " + C_BG + ";");
        HBox.setHgrow(connThreeLayout, Priority.ALWAYS); VBox.setVgrow(connThreeLayout, Priority.ALWAYS);

        VBox left = buildFavoritesPanel(); left.setPrefWidth(250); left.setMinWidth(210);
        VBox center = buildConnectionForm();
        kvConfigPanelRef = buildKvConfigPanel(); kvConfigPanelRef.setPrefWidth(330); kvConfigPanelRef.setMinWidth(270);
        kvConfigPanelRef.setVisible(false); kvConfigPanelRef.setManaged(false); // 默认隐藏

        connThreeLayout.getChildren().addAll(left, center, kvConfigPanelRef);
        connectionPage.getChildren().add(connThreeLayout);
        VBox.setVgrow(connThreeLayout, Priority.ALWAYS);
    }

    private VBox buildFavoritesPanel() {
        VBox p = new VBox();
        p.setStyle("-fx-background-color: " + C_WHITE + "; -fx-border-color: " + C_BORDER + "; -fx-border-width: 0 1 0 0;");
        p.getChildren().add(new Label("收藏夹") {{ getStyleClass().add("panel-header"); }});
        favoritesList.getStyleClass().add("fav-list");
        favoritesList.getSelectionModel().selectedItemProperty().addListener((o, ov, v) -> {
            if (v != null) { String[] ps = v.split("\\("); if (ps.length >= 2) { connNameField.setText(ps[0].trim()); connNamesrvField.setText(ps[1].replace(")","").trim()); updateKvConfigAddr(ps[1].replace(")","").trim()); } }
        });
        VBox.setVgrow(favoritesList, Priority.ALWAYS); p.getChildren().add(favoritesList);
        HBox btns = new HBox(6); btns.setPadding(new Insets(10)); btns.setAlignment(Pos.CENTER);

        // 增加
        Button addBtn = new Button("\u2795"); addBtn.getStyleClass().add("btn-icon");
        addBtn.setTooltip(new Tooltip("增加"));
        addBtn.setOnAction(e -> {
            Alert dlg = new Alert(Alert.AlertType.CONFIRMATION, "确认添加连接？");
            dlg.setHeaderText("增加收藏");
            java.util.Optional<ButtonType> r = dlg.showAndWait();
            if (r.get() != ButtonType.OK) return;
            String name = connNameField.getText().trim();
            String ns = connNamesrvField.getText().trim();
            String entry = name + " (" + ns + ")";
            if (!favorites.contains(entry)) { favorites.add(entry); saveFavorites(); connStatusLabel.setText("\u2713 已添加并保存"); }
        });

        // 删除
        Button delBtn = new Button("\u2796"); delBtn.getStyleClass().add("btn-icon");
        delBtn.setTooltip(new Tooltip("删除"));
        delBtn.setOnAction(e -> {
            String sel = favoritesList.getSelectionModel().getSelectedItem();
            if (sel == null) { connStatusLabel.setText("请先选择一个连接"); return; }
            Alert dlg = new Alert(Alert.AlertType.CONFIRMATION, "确认删除连接\"" + sel + "\"？");
            dlg.setHeaderText("删除收藏");
            java.util.Optional<ButtonType> r = dlg.showAndWait();
            if (r.get() != ButtonType.OK) return;
            favorites.remove(sel); saveFavorites(); connStatusLabel.setText("\u2713 已删除并保存");
        });

        // 导入
        Button importBtn = new Button("\uD83D\uDCE5"); importBtn.getStyleClass().add("btn-icon");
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
                    if (name != null && ns != null) { String entry = name + " (" + ns + ")"; if (!favorites.contains(entry)) { favorites.add(entry); count++; } }
                }
                connStatusLabel.setText("\u2713 导入 " + count + " 个连接");
            } catch (Exception ex) { connStatusLabel.setText("\u274C 导入失败: " + ex.getMessage()); }
        });

        // 导出
        Button exportBtn = new Button("\uD83D\uDCE4"); exportBtn.getStyleClass().add("btn-icon");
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
                java.util.List<java.util.Map<String,String>> list = new java.util.ArrayList<>();
                for (String fav : favorites) { String[] ps = fav.split("\\("); if (ps.length >= 2) { java.util.Map<String,String> m = new java.util.LinkedHashMap<>(); m.put("name", ps[0].trim()); m.put("nameServer", ps[1].replace(")","").trim()); list.add(m); } }
                java.nio.file.Files.write(f.toPath(), com.alibaba.fastjson.JSON.toJSONString(list, true).getBytes("UTF-8"));
                connStatusLabel.setText("\u2713 已导出 " + list.size() + " 个连接");
            } catch (Exception ex) { connStatusLabel.setText("\u274C 导出失败: " + ex.getMessage()); }
        });

        btns.getChildren().addAll(addBtn, delBtn, importBtn, exportBtn);
        p.getChildren().add(btns);
        return p;
    }

    private VBox buildConnectionForm() {
        VBox p = new VBox(16); p.setPadding(new Insets(36,48,36,48)); p.setStyle("-fx-background-color: " + C_BG + ";"); HBox.setHgrow(p, Priority.ALWAYS);
        Label logo = new Label("\uD83D\uDE80"); logo.setFont(Font.font(28));
        Label t = new Label("连接配置"); t.setFont(Font.font("Arial Unicode MS", FontWeight.BOLD, 22)); t.setTextFill(Color.web(C_ACCENT));
        p.getChildren().add(new HBox(10, logo, t));
        p.getChildren().add(formField("名称", connNameField)); connNameField.getStyleClass().add("text-input"); connNameField.setPrefWidth(340);
        p.getChildren().add(formField("NameServer", connNamesrvField)); connNamesrvField.getStyleClass().add("text-input"); connNamesrvField.setPrefWidth(340);
        HBox chk = new HBox(24, authCheckBox, tlsCheckBox, nsConfigCheckBox); chk.setPadding(new Insets(2,0,2,0));
        authCheckBox.getStyleClass().add("check-box"); tlsCheckBox.getStyleClass().add("check-box"); nsConfigCheckBox.getStyleClass().add("check-box");
        // NameServer Config 勾选框控制右栏显示/隐藏
        nsConfigCheckBox.selectedProperty().addListener((o,ov,v) -> {
            kvConfigPanelRef.setVisible(v); kvConfigPanelRef.setManaged(v);
        });
        p.getChildren().add(chk);
        p.getChildren().add(formField("AccessKey", accessKeyField)); accessKeyField.getStyleClass().add("text-input"); accessKeyField.setPrefWidth(340); accessKeyField.setDisable(true);
        p.getChildren().add(formField("SecretKey", secretKeyField)); secretKeyField.getStyleClass().add("text-input"); secretKeyField.setPrefWidth(340); secretKeyField.setDisable(true);
        authCheckBox.selectedProperty().addListener((o,ov,v) -> { accessKeyField.setDisable(!v); secretKeyField.setDisable(!v); });
        HBox br = new HBox(12);
        connectBtn.getStyleClass().add("btn-primary"); connectBtn.setOnAction(e -> doConnect());
        Button flush = new Button("清空"); flush.getStyleClass().add("btn-secondary");
        flush.setOnAction(e -> resetFormToDefault());
        br.getChildren().addAll(connectBtn, flush, connStatusLabel); br.setPadding(new Insets(10,0,0,0));
        connStatusLabel.setStyle("-fx-text-fill: " + C_TEXT_3 + ";");
        p.getChildren().add(br);
        p.getChildren().add(new Region() {{ VBox.setVgrow(this, Priority.ALWAYS); }});
        return p;
    }

    private VBox buildKvConfigPanel() {
        VBox p = new VBox(); p.setStyle("-fx-background-color: " + C_WHITE + "; -fx-border-color: " + C_BORDER + "; -fx-border-width: 0 0 0 1;");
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
            Label k = new Label(kv[0]); k.getStyleClass().add("kv-key"); k.setPrefWidth(170);
            TextField v = new TextField(kv[1]);
            v.setStyle("-fx-background-color: transparent; -fx-text-fill: #165dff; -fx-border-color: transparent; -fx-font-size: 12px; -fx-alignment: CENTER_RIGHT;");
            v.focusedProperty().addListener((o,ov,focused) -> v.setStyle(focused ? "-fx-background-color: white; -fx-text-fill: #165dff; -fx-border-color: #e05c2a; -fx-border-radius: 3; -fx-font-size: 12px;" : "-fx-background-color: transparent; -fx-text-fill: #165dff; -fx-border-color: transparent; -fx-font-size: 12px; -fx-alignment: CENTER_RIGHT;"));
            HBox.setHgrow(v, Priority.ALWAYS);
            row.getChildren().addAll(k, v); kvList.getChildren().add(row);
            kvValueFields.put(kv[0], v);  // 存储引用
        }
        ScrollPane scroll = new ScrollPane(kvList); scroll.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;"); scroll.setFitToWidth(true); scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS); p.getChildren().add(scroll);
        return p;
    }

    /** 切换连接时更新 KV 配置中的 namesrvAddr */
    private void updateKvConfigAddr(String addr) {
        TextField v = kvValueFields.get("namesrvAddr");
        if (v != null) v.setText(addr);
    }

    // ═══ 主内容页面 ═══
    private void buildContentPage() {
        contentPage = new VBox();
        HBox topBar = new HBox(); topBar.getStyleClass().add("top-bar-dark");
        topConnLabel = new Label("\uD83D\uDE80 " + connNameField.getText()); topConnLabel.getStyleClass().add("conn-tab");
        Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);
        Button disc = new Button("\u23CF 断开"); disc.getStyleClass().add("btn-disconnect"); disc.setOnAction(e -> doDisconnect());
        topBar.getChildren().addAll(topConnLabel, sp, disc);
        contentPage.getChildren().add(topBar);

        HBox body = new HBox(); VBox.setVgrow(body, Priority.ALWAYS);

        // 左侧导航栏 - 大图标
        VBox sidebar = new VBox(8); sidebar.getStyleClass().add("icon-sidebar");
        navBrokerBtn = navIcon("\uD83C\uDFDB", "Broker");
        navTopicBtn = navIcon("\uD83D\uDCCB", "Topic");
        navConsumerBtn = navIcon("\uD83D\uDC65", "消费组");
        navTraceBtn = navIcon("\uD83D\uDD0D", "消息追踪");
        navBrokerBtn.setOnAction(e -> showBrokers());
        navTopicBtn.setOnAction(e -> showTopics());
        navConsumerBtn.setOnAction(e -> showConsumers());
        navTraceBtn.setOnAction(e -> showTrace());
        sidebar.getChildren().addAll(navBrokerBtn, navTopicBtn, navConsumerBtn, navTraceBtn);
        sidebar.getChildren().add(new Region() {{ VBox.setVgrow(this, Priority.ALWAYS); }});
        sidebar.getChildren().add(navIcon("\u2699", "设置"));

        // 中间列表栏
        VBox listPanel = new VBox(); listPanel.setPrefWidth(270); listPanel.setStyle("-fx-background-color: " + C_WHITE + "; -fx-border-color: " + C_BORDER + "; -fx-border-width: 0 1 0 0;");
        leftListTitle.getStyleClass().add("panel-header"); listPanel.getChildren().add(leftListTitle);
        TextField search = new TextField(); search.setPromptText("搜索..."); search.getStyleClass().add("search-input");
        HBox sw = new HBox(search); sw.setPadding(new Insets(0,12,8,12)); HBox.setHgrow(search, Priority.ALWAYS); listPanel.getChildren().add(sw);
        leftList.getStyleClass().add("left-list");
        leftList.getSelectionModel().selectedItemProperty().addListener((o,ov,v) -> { if (v != null) { currentSelectedItem = v; onLeftListSelect(v); } });
        VBox.setVgrow(leftList, Priority.ALWAYS); listPanel.getChildren().add(leftList);
        HBox lb = new HBox(6); lb.setPadding(new Insets(8,12,8,12));
        Button ref = new Button("\u27F3 刷新"); ref.getStyleClass().add("btn-ghost"); ref.setStyle("-fx-background-color: " + C_BG + "; -fx-border-color: " + C_BORDER + "; -fx-border-width: 1; -fx-border-radius: 5; -fx-background-radius: 5;");
        ref.setOnAction(e -> refreshCurrentView()); lb.getChildren().add(ref); listPanel.getChildren().add(lb);

        // 右侧详情
        VBox detailPanel = new VBox(); detailPanel.setStyle("-fx-background-color: " + C_BG + ";"); HBox.setHgrow(detailPanel, Priority.ALWAYS);
        detailTabs.getStyleClass().add("detail-tabs");
        detailTabs.getSelectionModel().selectedItemProperty().addListener((o,ov,tab) -> { if (tab != null && !currentSelectedItem.isEmpty()) onTabSelect(tab); });
        VBox.setVgrow(detailTabs, Priority.ALWAYS); detailPanel.getChildren().add(detailTabs);

        HBox statusBar = new HBox(16); statusBar.getStyleClass().add("status-bar");
        filterSystem.getStyleClass().add("check-filter"); filterSystem.setSelected(true);
        filterRetry.getStyleClass().add("check-filter"); filterRetry.setSelected(true);
        filterDlq.getStyleClass().add("check-filter"); filterDlq.setSelected(true);
        filterSystem.selectedProperty().addListener((o,ov,v) -> applyTopicFilter());
        filterRetry.selectedProperty().addListener((o,ov,v) -> applyTopicFilter());
        filterDlq.selectedProperty().addListener((o,ov,v) -> applyTopicFilter());
        statusBar.getChildren().addAll(
            filterSystem, filterRetry, filterDlq,
            new Region() {{ HBox.setHgrow(this, Priority.ALWAYS); }},
            bottomStatusBar);
        statusBar.setPrefHeight(32);
        detailPanel.getChildren().add(statusBar);

        body.getChildren().addAll(sidebar, listPanel, detailPanel);
        contentPage.getChildren().add(body);
    }

    // ═══ 导航视图 ═══
    private void showBrokers() {
        currentView = "brokers"; selectNav(navBrokerBtn); leftListTitle.setText("Broker 列表");
        detailTabs.getTabs().clear();
        detailTabs.getTabs().addAll(tableTab("基本信息", "broker_info"), tableTab("运行指标", "broker_metrics"), tableTab("配置", "broker_config"));
        loadData("Brokers", () -> {
            List<Map<String,Object>> brokers = service.getBrokers();
            List<String> names = new ArrayList<>();
            for (Map<String,Object> b : brokers) names.add(b.get("name") + " (" + b.get("brokerAddr") + ")");
            Platform.runLater(() -> { leftList.getItems().setAll(names); bottomStatusBar.setText("Broker: " + names.size() + "  |  集群: DefaultCluster"); });
        });
    }

    private void showTopics() {
        currentView = "topics"; selectNav(navTopicBtn); leftListTitle.setText("Topic 列表");
        detailTabs.getTabs().clear();
        detailTabs.getTabs().addAll(msgTab("消息"), tableTab("队列统计", "topic_stats"), tableTab("配置", "topic_config"), tableTab("路由信息", "topic_route"), tableTab("消费统计", "topic_consume"));

        // 发送消息按钮
        HBox topicBtns = new HBox(6); topicBtns.setPadding(new Insets(8,12,8,12));
        Button sendBtn = new Button("\u2709 发送消息"); sendBtn.getStyleClass().add("btn-ghost");
        sendBtn.setStyle("-fx-background-color: #e05c2a; -fx-text-fill: white; -fx-border-width: 0; -fx-background-radius: 5; -fx-padding: 6px 16px;");
        sendBtn.setOnAction(e -> showSendMessageDialog());
        topicBtns.getChildren().add(sendBtn);

        // 设置自定义 CellFactory 显示 topic 名称 + 类型标签
        leftList.setCellFactory(lv -> new ListCell<String>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); setText(null); return; }
                String type = getTopicType(item);
                int msgCount = 0; // TODO: 可从缓存获取
                HBox row = new HBox(6); row.setAlignment(Pos.CENTER_LEFT);
                Label name = new Label(item);
                name.setStyle("-fx-text-fill: #1d2129; -fx-font-size: 13px;");
                if (!type.isEmpty()) {
                    Label tag = new Label(type);
                    String tagColor = type.equals("SYSTEM") ? "#f53f3f" : type.equals("RETRY") ? "#ff7d00" : "#86909c";
                    tag.setStyle("-fx-background-color: " + tagColor + "22; -fx-text-fill: " + tagColor + "; -fx-font-size: 9px; -fx-background-radius: 3; -fx-padding: 1px 5px;");
                    row.getChildren().addAll(name, tag);
                } else {
                    row.getChildren().add(name);
                }
                setGraphic(row); setText(null);
            }
        });

        loadData("Topics", () -> {
            allTopics = service.getTopics();
            Platform.runLater(() -> applyTopicFilter());
        });
    }

    /** 获取 Topic 类型 */
    private String getTopicType(String topic) {
        if (topic.startsWith("%RETRY%")) return "RETRY";
        if (topic.startsWith("%DLQ%")) return "DLQ";
        if (topic.startsWith("SCHEDULE_TOPIC") || topic.startsWith("RMQ_SYS_") || topic.startsWith("DefaultCluster")
                || topic.startsWith("TBW102") || topic.startsWith("BenchmarkTest") || topic.startsWith("OFFSET")
                || topic.startsWith("rmq_sys_")) return "SYSTEM";
        return "";
    }

    /** 根据复选框过滤 Topic */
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

    private void showConsumers() {
        currentView = "consumers"; selectNav(navConsumerBtn); leftListTitle.setText("消费组列表");
        detailTabs.getTabs().clear();
        detailTabs.getTabs().addAll(tableTab("客户端", "consumer_clients"), tableTab("消费进度", "consumer_offsets"));
        loadData("Consumers", () -> {
            List<Map<String,Object>> groups = service.getConsumerGroups();
            List<String> names = new ArrayList<>();
            for (Map<String,Object> g : groups) names.add(String.valueOf(g.get("group")));
            Platform.runLater(() -> { leftList.getItems().setAll(names); bottomStatusBar.setText("消费组: " + names.size()); });
        });
    }

    private void showTrace() {
        currentView = "trace"; selectNav(navTraceBtn); leftListTitle.setText("消息追踪");
        detailTabs.getTabs().clear();
        // 追踪页面：输入 msgId 查询
        VBox traceBox = new VBox(16); traceBox.setPadding(new Insets(36,48,36,48)); traceBox.setStyle("-fx-background-color: " + C_WHITE + ";");
        Label title = new Label("消息追踪"); title.setFont(Font.font("Arial Unicode MS", FontWeight.BOLD, 18)); title.setTextFill(Color.web(C_ACCENT));
        traceBox.getChildren().add(title);
        HBox inputRow = new HBox(12); inputRow.setAlignment(Pos.CENTER_LEFT);
        Label lbl = new Label("消息ID:"); lbl.setStyle("-fx-text-fill: " + C_TEXT_2 + "; -fx-font-size: 13px;");
        TextField msgIdField = new TextField(); msgIdField.getStyleClass().add("text-input"); msgIdField.setPrefWidth(360); msgIdField.setPromptText("输入消息ID...");
        Button queryBtn = new Button("查询"); queryBtn.getStyleClass().add("btn-primary"); queryBtn.setStyle("-fx-padding: 9px 24px;");
        inputRow.getChildren().addAll(lbl, msgIdField, queryBtn);
        traceBox.getChildren().add(inputRow);

        TextArea resultArea = new TextArea(); resultArea.setEditable(false); resultArea.setWrapText(true);
        resultArea.setStyle("-fx-control-inner-background: #1e1e2e; -fx-text-fill: #cdd6f4; -fx-font-family: 'Menlo','Consolas',monospace; -fx-font-size: 12px;");
        resultArea.setPromptText("查询结果将显示在此...");
        VBox.setVgrow(resultArea, Priority.ALWAYS); traceBox.getChildren().add(resultArea);

        queryBtn.setOnAction(e -> {
            String msgId = msgIdField.getText().trim();
            if (msgId.isEmpty()) return;
            queryBtn.setDisable(true);
            loadData("消息追踪", () -> {
                // 尝试在所有 topic 中查找该消息
                List<String> topics = service.getTopics();
                Map<String,Object> found = null;
                for (String topic : topics) {
                    try { found = service.viewMessage(topic, msgId); if (found != null && !found.isEmpty()) break; } catch (Exception ignored) {}
                }
                final Map<String,Object> result = found;
                Platform.runLater(() -> {
                    queryBtn.setDisable(false);
                    if (result != null && !result.isEmpty()) {
                        StringBuilder sb = new StringBuilder();
                        for (Map.Entry<String,Object> en : result.entrySet()) {
                            sb.append(en.getKey()).append(": ").append(fmt(en.getValue())).append("\n");
                        }
                        resultArea.setText(sb.toString());
                        bottomStatusBar.setText("找到消息: " + msgId);
                    } else {
                        resultArea.setText("未找到消息: " + msgId);
                        bottomStatusBar.setText("未找到消息");
                    }
                });
            });
        });

        Tab tab = new Tab("消息追踪"); tab.setClosable(false); tab.setUserData("trace"); tab.setContent(traceBox);
        detailTabs.getTabs().add(tab);
        leftList.getItems().clear();
        bottomStatusBar.setText("输入消息ID进行追踪");
    }

    private void selectNav(ToggleButton sel) { for (ToggleButton b : new ToggleButton[]{navBrokerBtn,navTopicBtn,navConsumerBtn,navTraceBtn}) b.setSelected(b == sel); }

    private void onLeftListSelect(String item) {
        if (detailTabs.getTabs().isEmpty()) return;
        Tab t = detailTabs.getTabs().get(0);
        detailTabs.getSelectionModel().select(t);
        onTabSelect(t);
    }

    private void onTabSelect(Tab tab) {
        String type = (String) tab.getUserData();
        if (type == null || type.equals("messages") || type.equals("trace")) return;
        String item = currentSelectedItem;
        if (item.isEmpty()) return;

        switch (type) {
            case "broker_info":
                String bn = item.split(" \\(")[0];
                loadData("基本信息", () -> {
                    List<Map<String,Object>> brokers = service.getBrokers();
                    List<Map<String,Object>> rows = new ArrayList<>();
                    for (Map<String,Object> b : brokers) if (bn.equals(String.valueOf(b.get("name")))) for (Map.Entry<String,Object> e : b.entrySet()) rows.add(kvRow(e.getKey(), e.getValue()));
                    Platform.runLater(() -> fillTab(tab, rows, "name","value"));
                });
                break;
            case "broker_metrics":
                String addr = item.contains("(") ? item.replaceAll(".*\\((.*?)\\).*","$1") : item;
                loadData("运行指标", () -> {
                    Map<String,Object> rt = service.getBrokerRuntimeInfo(addr);
                    List<Map<String,Object>> rows = new ArrayList<>();
                    for (Map.Entry<String,Object> e : rt.entrySet()) {
                        String key = e.getKey();
                        // 只显示指标类数据
                        if (key.contains("Tps") || key.contains("Total") || key.contains("Count")
                                || key.contains("Size") || key.contains("Diff") || key.contains("Max")
                                || key.contains("Min") || key.contains("Avg") || key.contains("put")
                                || key.contains("get") || key.contains("Msg")) {
                            rows.add(kvRow(key, e.getValue()));
                        }
                    }
                    if (rows.isEmpty()) { for (Map.Entry<String,Object> e : rt.entrySet()) rows.add(kvRow(e.getKey(), e.getValue())); }
                    Platform.runLater(() -> fillTab(tab, rows, "name","value"));
                });
                break;
            case "broker_config":
                String addr2 = item.contains("(") ? item.replaceAll(".*\\((.*?)\\).*","$1") : item;
                loadData("配置", () -> {
                    Map<String,Object> rt = service.getBrokerRuntimeInfo(addr2);
                    List<Map<String,Object>> rows = new ArrayList<>();
                    for (Map.Entry<String,Object> e : rt.entrySet()) {
                        String key = e.getKey();
                        // 只显示配置类数据（排除指标）
                        if (!(key.contains("Tps") || key.contains("Total") || key.contains("Count")
                                || key.contains("Size") || key.contains("Diff") || key.contains("Max")
                                || key.contains("Min") || key.contains("Avg") || key.contains("put")
                                || key.contains("get") || key.contains("Msg"))) {
                            rows.add(kvRow(key, e.getValue()));
                        }
                    }
                    if (rows.isEmpty()) { for (Map.Entry<String,Object> e : rt.entrySet()) rows.add(kvRow(e.getKey(), e.getValue())); }
                    Platform.runLater(() -> fillTab(tab, rows, "name","value"));
                });
                break;
            case "topic_stats":
                loadData("队列统计", () -> { List<Map<String,Object>> s = service.getTopicStats(item); Platform.runLater(() -> fillTab(tab, s, "broker","queueId","minOffset","maxOffset","lastUpdate")); });
                break;
            case "topic_config":
                loadData("配置", () -> { List<Map<String,Object>> c = service.getTopicConfig(item); Platform.runLater(() -> fillTab(tab, c, "broker","queueId","minOffset","maxOffset")); });
                break;
            case "topic_route":
                loadData("路由", () -> { List<Map<String,Object>> r = service.getTopicRouteInfo(item); Platform.runLater(() -> fillTab(tab, r, "brokerName","readQueueNums","writeQueueNums","perm","topicSysFlag")); });
                break;
            case "topic_consume":
                loadData("消费统计", () -> { List<Map<String,Object>> cs = service.getTopicConsumeStats(item); Platform.runLater(() -> fillTab(tab, cs, "group","broker","queueId","consumeOffset","brokerOffset","diff")); });
                break;
            case "consumer_clients":
                loadData("客户端", () -> { List<Map<String,Object>> cl = service.getConsumerClients(item); Platform.runLater(() -> fillTab(tab, cl, "clientId","clientAddr","language","version")); });
                break;
            case "consumer_offsets":
                loadData("消费进度", () -> {
                    List<Map<String,Object>> gs = service.getConsumerGroups();
                    List<Map<String,Object>> rows = new ArrayList<>();
                    for (Map<String,Object> g : gs) if (item.equals(String.valueOf(g.get("group")))) { rows.add(kvRow("group", g.get("group"))); rows.add(kvRow("consumeTps", g.get("consumeTps"))); rows.add(kvRow("diffTotal", g.get("diffTotal"))); }
                    Platform.runLater(() -> fillTab(tab, rows, "name","value"));
                });
                break;
        }
    }

    private Map<String,Object> kvRow(String k, Object v) { Map<String,Object> r = new LinkedHashMap<>(); r.put("name",k); r.put("value",v); return r; }

    @SuppressWarnings("unchecked")
    private void fillTab(Tab tab, List<Map<String,Object>> data, String... cols) {
        if (!(tab.getContent() instanceof VBox)) return;
        VBox vbox = (VBox) tab.getContent();
        if (vbox.getChildren().isEmpty() || !(vbox.getChildren().get(0) instanceof TableView)) return;
        TableView<Map<String,Object>> table = (TableView<Map<String,Object>>) vbox.getChildren().get(0);
        table.getColumns().clear();
        for (int i = 0; i < cols.length; i++) {
            String c = cols[i];
            TableColumn<Map<String,Object>,String> col = new TableColumn<>(c);
            col.setCellValueFactory(d -> new SimpleStringProperty(fmt(d.getValue().get(c))));
            if (i < cols.length - 1) {
                col.setPrefWidth(180);  // 非最后一列固定宽度
            } else {
                col.prefWidthProperty().bind(table.widthProperty().subtract(
                    javafx.beans.binding.Bindings.size(table.getColumns()).subtract(1).multiply(180).add(18)
                ));  // 最后一列自动充满
            }
            table.getColumns().add(col);
        }
        table.getItems().setAll(data);
    }

    private String fmt(Object v) { if (v == null) return ""; if (v instanceof Long && (long)v > 1000000000000L) return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date((long)v)); return v.toString(); }

    private void refreshCurrentView() { switch (currentView) { case "brokers": showBrokers(); break; case "topics": showTopics(); break; case "consumers": showConsumers(); break; case "trace": showTrace(); break; } }

    // ═══ Tab 工厂 ═══
    private Tab tableTab(String title, String type) {
        Tab tab = new Tab(title); tab.setClosable(false); tab.setUserData(type);
        TableView<Map<String,Object>> table = new TableView<>(); table.getStyleClass().add("table-view"); table.setPlaceholder(new Label("请先在左侧选择一项"));
        VBox.setVgrow(table, Priority.ALWAYS);
        tab.setContent(new VBox(table) {{ setStyle("-fx-background-color: " + C_WHITE + ";"); }});
        return tab;
    }

    private Tab msgTab(String title) {
        Tab tab = new Tab(title); tab.setClosable(false); tab.setUserData("messages");
        VBox box = new VBox(0); box.setStyle("-fx-background-color: " + C_WHITE + ";");

        // 工具栏
        HBox toolbar = new HBox(8); toolbar.getStyleClass().add("detail-toolbar");
        Button play = new Button("\u25B6 加载"); play.getStyleClass().add("btn-tool");
        Button clear = new Button("\u2716 清空"); clear.getStyleClass().add("btn-tool");
        Separator sep = new Separator(javafx.geometry.Orientation.VERTICAL);
        ToggleGroup rg = new ToggleGroup();
        RadioButton rEar = new RadioButton("最早"); rEar.setToggleGroup(rg); rEar.setSelected(true); rEar.getStyleClass().add("radio-btn");
        RadioButton rLat = new RadioButton("最新"); rLat.setToggleGroup(rg); rLat.getStyleClass().add("radio-btn");
        RadioButton rOff = new RadioButton("Offset"); rOff.setToggleGroup(rg); rOff.getStyleClass().add("radio-btn");
        RadioButton rId = new RadioButton("消息ID"); rId.setToggleGroup(rg); rId.getStyleClass().add("radio-btn");
        RadioButton rKey = new RadioButton("消息Key"); rKey.setToggleGroup(rg); rKey.getStyleClass().add("radio-btn");
        Region ts = new Region(); HBox.setHgrow(ts, Priority.ALWAYS);
        Label maxL = new Label("最大条数:"); maxL.setStyle("-fx-text-fill: " + C_TEXT_3 + "; -fx-font-size: 12px;");
        ComboBox<String> maxBox = new ComboBox<>(); maxBox.getItems().addAll("32","50","100","500"); maxBox.setValue("32"); maxBox.getStyleClass().add("combo-box");
        toolbar.getChildren().addAll(play, clear, sep, rEar, rLat, rOff, rId, rKey, ts, maxL, maxBox);
        box.getChildren().add(toolbar);

        // 消息列表 + 详情
        SplitPane split = new SplitPane(); split.setOrientation(javafx.geometry.Orientation.HORIZONTAL); split.setDividerPositions(0.35);
        ListView<String> msgList = new ListView<>(); msgList.getStyleClass().add("msg-list"); msgList.setPlaceholder(new Label("点击「加载」按钮获取消息"));

        VBox detailBox = new VBox();
        HBox fmtBar = new HBox(8); fmtBar.setPadding(new Insets(8,12,8,12)); fmtBar.setAlignment(Pos.CENTER_LEFT); fmtBar.setStyle("-fx-background-color: #fafbfc; -fx-border-color: #e4e6eb; -fx-border-width: 0 0 1 0;");
        ComboBox<String> fmtBox = new ComboBox<>(); fmtBox.getItems().addAll("JSON","RAW","XML","HEX"); fmtBox.setValue("JSON"); fmtBox.getStyleClass().add("combo-box");
        fmtBar.getChildren().addAll(new Label("格式:") {{ setStyle("-fx-text-fill: " + C_TEXT_3 + "; -fx-font-size: 11px;"); }}, fmtBox, new Region() {{ HBox.setHgrow(this, Priority.ALWAYS); }}, new Button("复制") {{ getStyleClass().add("btn-ghost"); }});
        detailBox.getChildren().add(fmtBar);

        TextArea jsonArea = new TextArea(); jsonArea.setEditable(false); jsonArea.setWrapText(true);
        jsonArea.setStyle("-fx-control-inner-background: #1e1e2e; -fx-text-fill: #cdd6f4; -fx-font-family: 'Menlo','Consolas',monospace; -fx-font-size: 12px;");
        VBox.setVgrow(jsonArea, Priority.ALWAYS); detailBox.getChildren().add(jsonArea);

        HBox metaBar = new HBox(16); metaBar.getStyleClass().add("meta-bar");
        Label m1 = new Label("Broker: -"), m2 = new Label("QueueId: -"), m3 = new Label("Offset: -"), m4 = new Label("时间: -");
        for (Label l : new Label[]{m1,m2,m3,m4}) l.getStyleClass().add("meta-label");
        metaBar.getChildren().addAll(m1,m2,m3,m4);
        detailBox.getChildren().add(metaBar);

        split.getItems().addAll(msgList, detailBox);
        VBox.setVgrow(split, Priority.ALWAYS); box.getChildren().add(split);

        // 存储消息数据用于详情显示
        List<Map<String,Object>> msgData = new ArrayList<>();
        play.setOnAction(e -> {
            if (currentSelectedItem.isEmpty()) return;
            final int max = Integer.parseInt(maxBox.getValue());
            play.setDisable(true);
            loadData("消息", () -> {
                List<Map<String,Object>> msgs = service.pullMessages(currentSelectedItem, max);
                msgData.clear(); msgData.addAll(msgs);
                List<String> ids = new ArrayList<>();
                for (Map<String,Object> m : msgs) ids.add(String.valueOf(m.get("msgId")));
                Platform.runLater(() -> {
                    msgList.getItems().setAll(ids);
                    play.setDisable(false);
                    if (!ids.isEmpty()) { msgList.getSelectionModel().select(0); showMsg(msgs.get(0), jsonArea, m1,m2,m3,m4); }
                    bottomStatusBar.setText("消息数: " + msgs.size());
                });
            });
        });
        clear.setOnAction(e -> { msgList.getItems().clear(); msgData.clear(); jsonArea.clear(); });
        msgList.getSelectionModel().selectedItemProperty().addListener((o,ov,v) -> { if (v != null) for (Map<String,Object> m : msgData) if (v.equals(String.valueOf(m.get("msgId")))) { showMsg(m, jsonArea, m1,m2,m3,m4); break; } });

        tab.setContent(box);
        return tab;
    }

    private void showMsg(Map<String,Object> msg, TextArea area, Label m1, Label m2, Label m3, Label m4) {
        String body = String.valueOf(msg.get("body"));
        try { area.setText(com.alibaba.fastjson.JSON.toJSONString(com.alibaba.fastjson.JSON.parseObject(body), true)); } catch (Exception e) { area.setText(body); }
        m1.setText("Broker: " + msg.get("brokerName"));
        m2.setText("QueueId: " + msg.get("queueId"));
        m3.setText("Offset: " + msg.get("queueOffset"));
        Object ts = msg.get("storeTimestamp");
        m4.setText("时间: " + (ts instanceof Long ? new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date((long)ts)) : ts));
    }

    // ═══ 发送消息对话框 ═══
    private void showSendMessageDialog() {
        Dialog<Map<String,String>> dlg = new Dialog<>();
        dlg.setTitle("发送消息");
        dlg.setHeaderText("向 Topic 发送消息");

        VBox form = new VBox(12); form.setPadding(new Insets(20));

        HBox topicRow = new HBox(10); topicRow.setAlignment(Pos.CENTER_LEFT);
        topicRow.getChildren().add(new Label("Topic:") {{ setStyle("-fx-text-fill: #4e5969; -fx-pref-width: 70;"); }});
        ComboBox<String> topicBox = new ComboBox<>(); topicBox.getItems().addAll(leftList.getItems()); topicBox.getStyleClass().add("combo-box"); topicBox.setPrefWidth(340);
        if (currentSelectedItem != null && !currentSelectedItem.isEmpty()) topicBox.setValue(currentSelectedItem);
        topicRow.getChildren().add(topicBox); form.getChildren().add(topicRow);

        HBox tagRow = new HBox(10); tagRow.setAlignment(Pos.CENTER_LEFT);
        tagRow.getChildren().add(new Label("Tag:") {{ setStyle("-fx-text-fill: #4e5969; -fx-pref-width: 70;"); }});
        TextField tagField = new TextField(); tagField.getStyleClass().add("text-input"); tagField.setPrefWidth(340); tagField.setPromptText("可选");
        tagRow.getChildren().add(tagField); form.getChildren().add(tagRow);

        HBox keyRow = new HBox(10); keyRow.setAlignment(Pos.CENTER_LEFT);
        keyRow.getChildren().add(new Label("Keys:") {{ setStyle("-fx-text-fill: #4e5969; -fx-pref-width: 70;"); }});
        TextField keyField = new TextField(); keyField.getStyleClass().add("text-input"); keyField.setPrefWidth(340); keyField.setPromptText("可选");
        keyRow.getChildren().add(keyField); form.getChildren().add(keyRow);

        form.getChildren().add(new Label("消息内容:") {{ setStyle("-fx-text-fill: #4e5969;"); }});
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
                Platform.runLater(() -> bottomStatusBar.setText("✓ 消息已发送到 " + r.get("topic")));
            });
        });
    }

    // ═══ 连接 ═══
    private void doConnect() {
        final String ns = connNamesrvField.getText().trim();
        if (ns.isEmpty()) { connStatusLabel.setText("请输入 NameServer 地址"); connStatusLabel.getStyleClass().setAll("status-err"); return; }
        connectBtn.setDisable(true); connStatusLabel.setText("连接中..."); connStatusLabel.getStyleClass().setAll("status-wait");
        new Thread(() -> { try {
            service.connect(new ConnectionConfig(connNameField.getText(), ns));
            Platform.runLater(() -> { connStatusLabel.setText("\u2713 已连接"); connStatusLabel.getStyleClass().setAll("status-ok"); connectBtn.setDisable(false); if (topConnLabel != null) topConnLabel.setText("\uD83D\uDE80 " + connNameField.getText()); showContentPage(); showBrokers(); });
        } catch (Exception e) { Platform.runLater(() -> { connStatusLabel.setText("\u2717 " + e.getMessage()); connStatusLabel.getStyleClass().setAll("status-err"); connectBtn.setDisable(false); }); } }, "connect").start();
    }
    private void doDisconnect() { service.disconnect(); currentSelectedItem = ""; showConnectionPage(); }

    // ═══ 辅助 ═══
    private void loadData(String name, Task t) { new Thread(() -> { try { t.run(); } catch (Exception e) { Platform.runLater(() -> bottomStatusBar.setText("\u274C " + name + " 失败: " + e.getMessage())); } }, "load-"+name).start(); }
    private HBox formField(String label, TextField field) { HBox r = new HBox(); r.setAlignment(Pos.CENTER_LEFT); r.getChildren().addAll(new Label(label) {{ getStyleClass().add("form-label"); }}, field); return r; }

    private ToggleButton navIcon(String icon, String label) {
        VBox content = new VBox(4); content.setAlignment(Pos.CENTER);
        content.setPrefSize(72, 64); content.setMinSize(72, 64);
        Label ic = new Label(icon); ic.setFont(Font.font(32));
        ic.setTextFill(Color.WHITE); ic.setAlignment(Pos.CENTER); ic.setPrefWidth(72);
        Label tx = new Label(label); tx.setFont(Font.font(10));
        tx.setTextFill(Color.web("#9a9ba6")); tx.setAlignment(Pos.CENTER); tx.setPrefWidth(72);
        content.getChildren().addAll(ic, tx);
        ToggleButton btn = new ToggleButton();
        btn.setGraphic(content); btn.setContentDisplay(javafx.scene.control.ContentDisplay.GRAPHIC_ONLY);
        btn.getStyleClass().add("nav-icon");
        btn.setPrefSize(84, 76); btn.setMinSize(84, 76); btn.setMaxSize(84, 76);
        btn.setPadding(new Insets(0));
        btn.setAlignment(Pos.CENTER);
        btn.selectedProperty().addListener((o,ov,v) -> {
            tx.setTextFill(v ? Color.WHITE : Color.web("#9a9ba6"));
        });
        return btn;
    }

    @Override public void stop() { service.disconnect(); }
    public static void launchApp(String[] args) { launch(args); }

    // ═══ 持久化 ═══
    private static final String FAV_FILE = System.getProperty("user.home") + "/.rocketmq-manager/favorites.json";

    private void saveFavorites() {
        try {
            java.io.File dir = new java.io.File(FAV_FILE).getParentFile();
            if (!dir.exists()) dir.mkdirs();
            java.util.List<java.util.Map<String,String>> list = new java.util.ArrayList<>();
            for (String fav : favorites) {
                String[] ps = fav.split("\\(");
                if (ps.length >= 2) {
                    java.util.Map<String,String> m = new java.util.LinkedHashMap<>();
                    m.put("name", ps[0].trim());
                    m.put("nameServer", ps[1].replace(")","").trim());
                    list.add(m);
                }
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
                if (name != null && ns != null) favorites.add(name + " (" + ns + ")");
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    /** 新增表单默认值 */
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
