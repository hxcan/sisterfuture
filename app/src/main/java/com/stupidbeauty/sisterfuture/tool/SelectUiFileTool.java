package com.stupidbeauty.sisterfuture.tool;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import com.stupidbeauty.sisterfuture.accessibility.UiAccessibilityService;
import com.stupidbeauty.sisterfuture.utils.FileLogger;

import org.json.JSONObject;

import java.io.File;

/**
 * 文件选择工具（T1 #985904850752 —— 无障碍套件 8 个通用工具之 8）
 *
 * 用途：在目标 App 已弹出文件选择器后，定位到指定文件并选中它。
 *
 * ⚠️ 重要说明：
 * - 无障碍服务不能直接向目标 App 注入文件，必须走「目标 App 自己弹出选择器 → 无障碍点选」的路径
 * - 本工具负责「在选择器界面里找到目标文件并点击」
 * - 若选择器尚未弹出，可先用 clickUiElement 点目标 App 的「选择视频」按钮
 *
 * 实现策略（按优先级）：
 * 1. 系统选择器（DocumentsUI）：按文件名文本定位并点击
 * 2. App 自建相册：按文件名 / 时长 / 缩略图位置定位
 * 3. 降级：滚动列表查找
 */
public class SelectUiFileTool implements Tool {
    private static final String TAG = "SelectUiFileTool";
    private final Context context;

    public SelectUiFileTool(Context context) {
        this.context = context;
    }

    @Override
    public String getName() {
        return "selectUiFile";
    }

    @Override
    public JSONObject getDefinition() {
        try {
            JSONObject functionDef = new JSONObject();
            functionDef.put("name", "selectUiFile");
            functionDef.put("description", "在已弹出的文件选择器中，按文件名定位并选中指定文件。\\n" +
                "⚠️ 需先让目标 App 弹出选择器（例如先 clickUiElement 点它的「选择视频」按钮）。\\n" +
                "本工具负责在选择器界面里找到文件并点击选中。\\n" +
                "需要无障碍权限。");

            JSONObject parameters = new JSONObject();
            parameters.put("type", "object");
            parameters.put("properties", new JSONObject()
                .put("fileName", new JSONObject()
                    .put("type", "string")
                    .put("description", "要选中的文件名（如 未来姐姐.mp4），按包含匹配"))
                .put("filePath", new JSONObject()
                    .put("type", "string")
                    .put("description", "可选，文件在手机上的完整路径，用于校验文件存在性"))
                .put("maxScrolls", new JSONObject()
                    .put("type", "integer")
                    .put("description", "找不到时最多向下翻几页，默认 5"))
            );
            parameters.put("required", new org.json.JSONArray(new String[]{"fileName"}));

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

    @Override
    public JSONObject execute(JSONObject arguments) throws Exception {
        UiAccessibilityService service = UiToolSupport.requireService(context);
        if (service == null) {
            return UiToolSupport.permissionDeniedResult(context);
        }

        String fileName = arguments.optString("fileName", "");
        if (fileName.trim().isEmpty()) {
            throw new IllegalArgumentException("fileName 不能为空");
        }
        String filePath = arguments.optString("filePath", "");
        int maxScrolls = arguments.optInt("maxScrolls", 5);

        JSONObject result = new JSONObject();
        result.put("fileName", fileName);

        // 文件存在性校验（若提供了路径）
        if (!filePath.isEmpty()) {
            File f = new File(filePath);
            result.put("filePath", filePath);
            result.put("fileExists", f.exists());
            if (!f.exists()) {
                result.put("status", "failed");
                result.put("message", "指定的文件在手机上不存在：" + filePath);
                return result;
            }
        }

        // 构造选择器：按文件名包含匹配
        JSONObject selectorArgs = new JSONObject();
        selectorArgs.put("text", fileName);
        selectorArgs.put("textMode", "contains");
        com.stupidbeauty.sisterfuture.accessibility.UiSelector selector =
            UiToolSupport.parseSelector(selectorArgs);

        int scrolls = 0;
        while (true) {
            java.util.List<com.stupidbeauty.sisterfuture.accessibility.UiNode> hits =
                UiToolSupport.findInCurrent(service, selector);
            if (!hits.isEmpty()) {
                com.stupidbeauty.sisterfuture.accessibility.UiNode target = hits.get(0);
                String outcome = service.clickNode(target);
                result.put("status", outcome.contains("成功") ? "success" : "failed");
                result.put("message", outcome);
                result.put("target", target.describe());
                result.put("hitCount", hits.size());
                result.put("scrollsUsed", scrolls);
                result.put("elements", UiToolSupport.summarizeHits(hits));
                return result;
            }
            if (scrolls >= maxScrolls) {
                break;
            }
            String scrollOutcome = service.scrollContainer(true);
            if (!scrollOutcome.contains("成功")) {
                break;
            }
            scrolls++;
            UiAccessibilityService.sleepMs(500);
        }

        result.put("status", "failed");
        result.put("message", "在文件选择器中未找到 " + fileName + "（已向下翻 " + scrolls + " 页）。" +
            "请确认选择器已弹出、且文件在该目录下。可先 dumpUiHierarchy 查看当前界面。");
        result.put("scrollsUsed", scrolls);
        return result;
    }

    @Override
    public String getDefaultSystemPromptEnhancement() {
        return "当目标 App 已弹出文件选择器（系统选择器或 App 自建相册），需要选中某个视频/图片文件时，\\n" +
            "调用 selectUiFile 并传入 fileName。\\n" +
            "⚠️ 本工具不会主动弹出选择器，需先用 clickUiElement 点目标 App 的「选择视频」按钮。\\n" +
            "建议同时传 filePath 以便校验文件确实存在于手机上。";
    }
}