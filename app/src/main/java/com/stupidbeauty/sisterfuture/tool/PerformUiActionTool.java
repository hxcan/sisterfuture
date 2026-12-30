package com.stupidbeauty.sisterfuture.tool;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;

import com.stupidbeauty.sisterfuture.accessibility.UiAccessibilityService;
import com.stupidbeauty.sisterfuture.utils.FileLogger;

import org.json.JSONObject;

/**
 * 全局动作工具（T1 #985904850752 —— 无障碍套件 8 个通用工具之 6）
 *
 * 执行系统级全局动作：返回 / Home / 最近任务 / 通知栏 / 快捷设置 / 电源对话框 / 截屏。
 */
public class PerformUiActionTool implements Tool {
    private static final String TAG = "PerformUiActionTool";
    private final Context context;

    public PerformUiActionTool(Context context) {
        this.context = context;
    }

    @Override
    public String getName() {
        return "performUiAction";
    }

    @Override
    public JSONObject getDefinition() {
        try {
            JSONObject functionDef = new JSONObject();
            functionDef.put("name", "performUiAction");
            functionDef.put("description", "执行系统级全局动作：返回上一页 / 回到桌面 / 打开最近任务 / 下拉通知栏 / 打开快捷设置 / 锁屏。\\n" +
                "需要无障碍权限。");

            JSONObject parameters = new JSONObject();
            parameters.put("type", "object");
            parameters.put("properties", new JSONObject()
                .put("action", new JSONObject()
                    .put("type", "string")
                    .put("enum", new org.json.JSONArray(new String[]{
                        "back", "home", "recents", "notifications", "quickSettings", "powerDialog", "lockScreen", "takeScreenshot"}))
                    .put("description", "要执行的全局动作"))
            );
            parameters.put("required", new org.json.JSONArray(new String[]{"action"}));

            functionDef.put("parameters", parameters);
            return new JSONObject().put("type", "function").put("function", functionDef);
        } catch (Exception e) {
            FileLogger.e(TAG, "Failed to build definition", e);
            return new JSONObject();
        }
    }

    @Override
    public boolean shouldInclude() {
        return true;
    }

    @Override
    public boolean isAsync() {
        return false;
    }

    /**
     * 动作名 → 系统常量。
     */
    private int mapAction(String action)
    {
        if ("back".equalsIgnoreCase(action)) {
            return AccessibilityService.GLOBAL_ACTION_BACK;
        }
        if ("home".equalsIgnoreCase(action)) {
            return AccessibilityService.GLOBAL_ACTION_HOME;
        }
        if ("recents".equalsIgnoreCase(action)) {
            return AccessibilityService.GLOBAL_ACTION_RECENTS;
        }
        if ("notifications".equalsIgnoreCase(action)) {
            return AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS;
        }
        if ("quickSettings".equalsIgnoreCase(action)) {
            return AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS;
        }
        if ("powerDialog".equalsIgnoreCase(action)) {
            return AccessibilityService.GLOBAL_ACTION_POWER_DIALOG;
        }
        if ("lockScreen".equalsIgnoreCase(action)) {
            return AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN;
        }
        if ("takeScreenshot".equalsIgnoreCase(action)) {
            return AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT;
        }
        return -1;
    }

    @Override
    public JSONObject execute(JSONObject arguments) throws Exception {
        UiAccessibilityService service = UiToolSupport.requireService(context);
        if (service == null) {
            return UiToolSupport.permissionDeniedResult(context);
        }

        String action = arguments.optString("action", "");
        int actionId = mapAction(action);
        if (actionId == -1) {
            throw new IllegalArgumentException("不支持的动作: " + action);
        }

        boolean ok = service.performGlobalAction(actionId);

        JSONObject result = new JSONObject();
        result.put("status", ok ? "success" : "failed");
        result.put("message", ok ? "全局动作执行成功" : "全局动作执行失败");
        result.put("action", action);
        return result;
    }

    @Override
    public String getDefaultSystemPromptEnhancement() {
        return "当需要返回上一页、回到桌面、打开最近任务或通知栏时，调用 performUiAction。\\n" +
            "常用于自动化流程中「退出当前页面」或「从错误状态恢复」。";
    }
}