package com.stupidbeauty.sisterfuture.tool;

import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

import com.stupidbeauty.sisterfuture.accessibility.UiAccessibilityService;
import com.stupidbeauty.sisterfuture.utils.FileLogger;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

/**
 * 界面探针工具 —— dump 当前界面的完整 View 树
 *
 * T1 #985904850752 —— 无障碍套件核心能力（8 个通用工具之 1）
 *
 * 用途：
 * - 分析任意 App 的界面结构（草聊 / 微信 / 任何 App）
 * - 为后续自动化脚本确定选择器（resource-id / 文本 / 坐标）
 * - 调试：发布流程卡在哪一步、按钮长什么样
 *
 * 需要的权限：
 * - 无障碍服务授权（系统设置 → 无障碍 → 已下载的应用 → 未来姐姐）
 *
 * 输出：
 * - 直接返回精简后的节点摘要（避免全量 JSON 撑爆上下文）
 * - 完整 JSON 落盘到 /sdcard/Download/a11y_probe/，可用 readPhoneFile 读取
 */
public class DumpUiHierarchyTool implements Tool {
    private static final String TAG = "DumpUiHierarchyTool";
    private final Context context;

    public DumpUiHierarchyTool(Context context) {
        this.context = context;
    }

    @Override
    public String getName() {
        return "dumpUiHierarchy";
    }

    @Override
    public JSONObject getDefinition() {
        try {
            JSONObject functionDef = new JSONObject();
            functionDef.put("name", "dumpUiHierarchy");
            functionDef.put("description", "界面探针：dump 当前屏幕的完整 View 树结构。\\n" +
                "返回前台应用的包名、屏幕尺寸、节点数量、可点元素数量，以及每个节点的\\n" +
                "文本 / resource-id / content-desc / 类名 / 坐标 / 是否可点击。\\n" +
                "完整 JSON 会落盘到 /sdcard/Download/a11y_probe/，可用 readPhoneFile 读取全文。\\n" +
                "需要在系统设置中授予无障碍权限给本应用。\\n" +
                "若返回 suspectedSelfDrawn=true，说明该 App 是自绘界面（如 Flutter），无障碍读不到真实结构，\\n" +
                "此时需改用坐标点击 + 截图识别路线。");

            JSONObject parameters = new JSONObject();
            parameters.put("type", "object");
            parameters.put("properties", new JSONObject()
                .put("tag", new JSONObject()
                    .put("type", "string")
                    .put("description", "可选，落盘文件名标签（便于区分多次探针）"))
                .put("maxNodes", new JSONObject()
                    .put("type", "integer")
                    .put("description", "返回摘要中的最大节点数，默认 120。完整数据始终落盘，不受此限制。"))
                .put("onlyClickable", new JSONObject()
                    .put("type", "boolean")
                    .put("description", "是否只返回可点击的节点，默认 false。"))
            );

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
     * 引导用户前往无障碍设置授权。
     */
    private void openAccessibilitySettings() {
        try {
            Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            FileLogger.i(TAG, "Opened accessibility settings");
        } catch (Exception e) {
            FileLogger.e(TAG, "Failed to open accessibility settings", e);
        }
    }

    @Override
    public JSONObject execute(JSONObject arguments) throws Exception {
        String tag = arguments.optString("tag", "probe");
        int maxNodes = arguments.optInt("maxNodes", 120);
        boolean onlyClickable = arguments.optBoolean("onlyClickable", false);

        UiAccessibilityService service = UiAccessibilityService.getInstance();
        if (service == null) {
            openAccessibilitySettings();
            JSONObject errorResult = new JSONObject();
            errorResult.put("status", "error");
            errorResult.put("error", "permission_denied");
            errorResult.put("message", "无障碍服务未启用。已自动打开设置页面，请前往 系统设置 → 无障碍 → 已下载的应用 → 未来姐姐 → 开启。开启后再次调用此工具即可。");
            errorResult.put("action", "已自动跳转到系统设置，请授权后重试");
            return errorResult;
        }

        JSONObject full = service.runProbe(tag);
        JSONArray allNodes = full.optJSONArray("nodes");

        // 构建精简摘要：优先保留有信息的节点（文本 / id / desc / 可点）
        JSONArray summary = new JSONArray();
        if (allNodes != null) {
            for (int i = 0; i < allNodes.length() && summary.length() < maxNodes; i++) {
                JSONObject node = allNodes.optJSONObject(i);
                if (node == null) {
                    continue;
                }
                boolean clickable = node.optBoolean("clickable", false);
                boolean hasText = !node.optString("text", "").isEmpty();
                boolean hasId = !node.optString("resourceId", "").isEmpty();
                boolean hasDesc = !node.optString("contentDesc", "").isEmpty();
                if (onlyClickable && !clickable) {
                    continue;
                }
                if (!onlyClickable && !clickable && !hasText && !hasId && !hasDesc) {
                    // 无信息的容器节点，跳过以节省上下文
                    continue;
                }
                summary.put(node);
            }
        }

        JSONObject result = new JSONObject();
        result.put("status", "success");
        result.put("packageName", full.optString("packageName", ""));
        result.put("screenSize", full.optJSONObject("screenSize"));
        result.put("nodeCount", full.optInt("nodeCount", 0));
        result.put("clickableCount", full.optInt("clickableCount", 0));
        result.put("suspectedSelfDrawn", full.optBoolean("suspectedSelfDrawn", false));
        result.put("savedTo", full.optString("savedTo", ""));
        result.put("nodes", summary);
        result.put("returnedCount", summary.length());
        result.put("note", "完整节点树已落盘，可用 readPhoneFile 读取 savedTo 路径的文件查看全部节点。" +
            (returnedCount < nodeCount 时提示截断)");
        return result;
    }

    @Override
    public String getDefaultSystemPromptEnhancement() {
        return "当需要了解手机上某个应用当前界面的结构（有哪些按钮、输入框、文字）时，调用 dumpUiHierarchy。\\n" +
            "典型场景：分析某个 App 的发布入口、确认某个按钮是否存在、排查自动化流程卡在哪一步。\\n" +
            "返回值里 suspectedSelfDrawn=true 表示该界面是自绘的（Flutter 等），无障碍读不到真实结构，\\n" +
            "此时应改用坐标点击 + 截图识别的路线，不要反复依赖节点树。";
    }
}