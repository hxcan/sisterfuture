package com.stupidbeauty.sisterfuture.tool;

import android.content.Context;

import com.stupidbeauty.sisterfuture.accessibility.UiAccessibilityService;
import com.stupidbeauty.sisterfuture.accessibility.UiNode;
import com.stupidbeauty.sisterfuture.accessibility.UiSelector;
import com.stupidbeauty.sisterfuture.utils.FileLogger;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

/**
 * 界面脚本执行工具（T1 #985904850752 —— 无障碍套件 8 个通用工具之 7）
 *
 * ⭐ 执行一串界面操作步骤，一条命令跑完整流程。
 *
 * 支持的步骤（action）：
 *   wait         等待固定毫秒              {"action":"wait","ms":800}
 *   waitForText  等待某文本出现           {"action":"waitForText","text":"发布成功","timeoutMs":10000}
 *   click        点击匹配元素             {"action":"click","text":"发动态"}
 *   input        向输入框写入文本         {"action":"input","text":"未来姐姐","target":{"text":"标题"}}
 *   scroll       翻动容器                 {"action":"scroll","direction":"down"}
 *   scrollTo     滚动元素到可见           {"action":"scrollTo","text":"发布"}
 *   assert       断言某文本存在           {"action":"assert","text":"发布成功"}
 *   global       执行全局动作             {"action":"global","action":"back"}
 *   tap          坐标点击                 {"action":"tap","x":100,"y":200}
 *   selectFile   选中文件                 {"action":"selectFile","fileName":"未来姐姐.mp4"}
 *   dump         记录一次探针快照         {"action":"dump","tag":"beforePublish"}
 *
 * 语义：任一步失败即中止，返回失败步骤索引 + 该步的现场元素摘要。
 * 每步都产出结构化结果（成功/失败/耗时/说明）。
 */
public class RunUiScriptTool implements Tool {
    private static final String TAG = "RunUiScriptTool";
    private final Context context;

    public RunUiScriptTool(Context context) {
        this.context = context;
    }

    @Override
    public String getName() {
        return "runUiScript";
    }

    @Override
    public JSONObject getDefinition() {
        try {
            JSONObject functionDef = new JSONObject();
            functionDef.put("name", "runUiScript");
            functionDef.put("description", "执行一串界面操作步骤，一条命令跑完整流程。\\n" +
                "支持的 action：wait / waitForText / click / input / scroll / scrollTo / assert / global / tap / selectFile / dump。\\n" +
                "任一步失败即中止，返回失败步骤索引与现场元素摘要，便于定位。\\n" +
                "需要无障碍权限。");

            JSONObject stepSchema = new JSONObject();
            stepSchema.put("type", "object");
            // 用独立变量构造，避免深层链式嵌套导致括号配对错误
            JSONObject stepProps = new JSONObject();
            stepProps.put("action", new JSONObject()
                .put("type", "string")
                .put("enum", new org.json.JSONArray(new String[]{
                    "wait", "waitForText", "click", "input", "scroll", "scrollTo",
                    "assert", "global", "tap", "selectFile", "dump"}))
                .put("description", "步骤类型"));
            stepProps.put("ms", new JSONObject()
                .put("type", "integer")
                .put("description", "wait 的等待毫秒数"));
            stepProps.put("timeoutMs", new JSONObject()
                .put("type", "integer")
                .put("description", "waitForText / assert 的超时毫秒，默认 10000"));
            stepProps.put("text", new JSONObject()
                .put("type", "string")
                .put("description", "匹配文本 / 要写入的文本 / 断言文本"));
            stepProps.put("textMode", new JSONObject()
                .put("type", "string")
                .put("enum", new org.json.JSONArray(new String[]{"exact", "contains", "regex"}))
                .put("description", "文本匹配模式，默认 exact"));
            stepProps.put("resourceId", new JSONObject()
                .put("type", "string")
                .put("description", "按 resource-id 匹配"));
            stepProps.put("contentDesc", new JSONObject()
                .put("type", "string")
                .put("description", "按 content-desc 匹配"));
            stepProps.put("className", new JSONObject()
                .put("type", "string")
                .put("description", "按类名匹配"));
            stepProps.put("index", new JSONObject()
                .put("type", "integer")
                .put("description", "命中候选中的下标，默认 0"));
            stepProps.put("target", new JSONObject()
                .put("type", "object")
                .put("description", "input 步骤的定位目标（子对象，字段同选择器）"));
            stepProps.put("direction", new JSONObject()
                .put("type", "string")
                .put("enum", new org.json.JSONArray(new String[]{"down", "up"}))
                .put("description", "scroll 方向，默认 down"));
            stepProps.put("globalAction", new JSONObject()
                .put("type", "string")
                .put("description", "global 步骤的全局动作名（back/home/recents/notifications）"));
            stepProps.put("x", new JSONObject()
                .put("type", "integer")
                .put("description", "tap 的坐标 X"));
            stepProps.put("y", new JSONObject()
                .put("type", "integer")
                .put("description", "tap 的坐标 Y"));
            stepProps.put("durationMs", new JSONObject()
                .put("type", "integer")
                .put("description", "tap 的按压时长毫秒，默认 60。自定义控件过滤短手势时可调大（如 150）。"));
            stepProps.put("fileName", new JSONObject()
                .put("type", "string")
                .put("description", "selectFile 要选中的文件名"));
            stepProps.put("tag", new JSONObject()
                .put("type", "string")
                .put("description", "dump 步骤的落盘标签"));
            stepSchema.put("properties", stepProps);

            JSONObject parameters = new JSONObject();
            parameters.put("type", "object");
            JSONObject paramProps = new JSONObject();
            paramProps.put("steps", new JSONObject()
                .put("type", "array")
                .put("description", "要依次执行的步骤列表")
                .put("items", stepSchema));
            parameters.put("properties", paramProps);
            parameters.put("required", new org.json.JSONArray(new String[]{"steps"}));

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

        JSONArray steps = arguments.optJSONArray("steps");
        if (steps == null || steps.length() == 0) {
            throw new IllegalArgumentException("steps 不能为空：请提供要执行的步骤列表");
        }

        JSONArray stepResults = new JSONArray();
        int failedIndex = -1;
        String failedMessage = null;
        JSONArray failedContext = new JSONArray();

        for (int i = 0; i < steps.length(); i++) {
            JSONObject step = steps.optJSONObject(i);
            if (step == null) {
                continue;
            }
            long start = System.currentTimeMillis();
            String action = step.optString("action", "").trim();
            JSONObject stepResult = new JSONObject();
            stepResult.put("index", i);
            stepResult.put("action", action);
            boolean ok = true;
            String message = "";

            try {
                if ("wait".equalsIgnoreCase(action)) {
                    long ms = step.optLong("ms", 500);
                    UiAccessibilityService.sleepMs(ms);
                    message = "等待 " + ms + " 毫秒";
                }
                else if ("waitForText".equalsIgnoreCase(action)) {
                    ok = waitForText(service, step, stepResult);
                    message = ok ? "已出现目标文本" : "等待超时，目标文本未出现";
                }
                else if ("click".equalsIgnoreCase(action)) {
                    ok = doClick(service, step, stepResult);
                    message = ok ? "点击成功" : "点击失败";
                }
                else if ("input".equalsIgnoreCase(action)) {
                    ok = doInput(service, step, stepResult);
                    message = ok ? "写入成功" : "写入失败";
                }
                else if ("scroll".equalsIgnoreCase(action)) {
                    boolean forward = !"up".equalsIgnoreCase(step.optString("direction", "down"));
                    String outcome = service.scrollContainer(forward);
                    ok = outcome.contains("成功");
                    message = outcome;
                }
                else if ("scrollTo".equalsIgnoreCase(action)) {
                    ok = doScrollTo(service, step, stepResult);
                    message = ok ? "滚动到可见成功" : "滚动到可见失败";
                }
                else if ("assert".equalsIgnoreCase(action)) {
                    ok = waitForText(service, step, stepResult);
                    message = ok ? "断言通过" : "断言失败，目标文本未出现";
                }
                else if ("global".equalsIgnoreCase(action)) {
                    int actionId = mapGlobal(step.optString("globalAction", "back"));
                    ok = actionId != -1 && service.execGlobalAction(actionId);
                    message = ok ? "全局动作成功" : "全局动作失败";
                }
                else if ("tap".equalsIgnoreCase(action)) {
                    ok = service.tapAt(step.optInt("x", 0), step.optInt("y", 0), step.optLong("durationMs", 60));
                    message = ok ? "坐标点击成功" : "坐标点击失败";
                }
                else if ("selectFile".equalsIgnoreCase(action)) {
                    ok = doSelectFile(service, step, stepResult);
                    message = ok ? "文件选中成功" : "文件选中失败";
                }
                else if ("dump".equalsIgnoreCase(action)) {
                    JSONObject probe = service.runProbe(step.optString("tag", "script"));
                    stepResult.put("savedTo", probe.optString("savedTo", ""));
                    message = "探针快照已落盘";
                }
                else {
                    ok = false;
                    message = "未知的步骤类型: " + action;
                }
            }
            catch (Exception e) {
                ok = false;
                message = "步骤异常: " + e.getMessage();
                FileLogger.e(TAG, "Step " + i + " (" + action + ") failed", e);
            }

            stepResult.put("success", ok);
            stepResult.put("message", message);
            stepResult.put("elapsedMs", System.currentTimeMillis() - start);
            stepResults.put(stepResult);

            if (!ok) {
                failedIndex = i;
                failedMessage = message;
                failedContext = currentElements(service);
                break;
            }
        }

        JSONObject result = new JSONObject();
        result.put("status", failedIndex == -1 ? "success" : "failed");
        result.put("message", failedIndex == -1
            ? "全部 " + steps.length() + " 步执行成功"
            : "在第 " + failedIndex + " 步中止：" + failedMessage);
        result.put("totalSteps", steps.length());
        result.put("executedSteps", stepResults.length());
        result.put("failedStepIndex", failedIndex);
        result.put("steps", stepResults);
        if (failedIndex != -1) {
            result.put("failureContext", failedContext);
            result.put("hint", "已附上失败时的界面元素摘要，可用 dumpUiHierarchy 查看完整结构后调整脚本。");
        }
        return result;
    }

    /**
     * 等待某文本出现（轮询）。
     */
    private boolean waitForText(UiAccessibilityService service, JSONObject step, JSONObject stepResult) throws Exception {
        String text = step.optString("text", "");
        long timeout = step.optLong("timeoutMs", 10000);
        long deadline = System.currentTimeMillis() + timeout;
        JSONObject selectorArgs = new JSONObject();
        selectorArgs.put("text", text);
        selectorArgs.put("textMode", step.optString("textMode", "contains"));
        UiSelector selector = UiToolSupport.parseSelector(selectorArgs);
        while (System.currentTimeMillis() < deadline) {
            List<UiNode> hits = UiToolSupport.findInCurrent(service, selector);
            if (!hits.isEmpty()) {
                stepResult.put("found", hits.get(0).describe());
                return true;
            }
            UiAccessibilityService.sleepMs(300);
        }
        return false;
    }

    /**
     * 点击步骤。
     */
    private boolean doClick(UiAccessibilityService service, JSONObject step, JSONObject stepResult) throws Exception {
        if (step.has("x") && step.has("y")) {
            return service.tapAt(step.optInt("x", 0), step.optInt("y", 0));
        }
        UiSelector selector = buildSelector(step);
        List<UiNode> hits = UiToolSupport.findInCurrent(service, selector);
        if (hits.isEmpty()) {
            return false;
        }
        UiNode target = hits.get(0);
        stepResult.put("target", target.describe());
        String outcome = service.clickNode(target);
        stepResult.put("clickOutcome", outcome);
        return outcome.contains("成功");
    }

    /**
     * 写入步骤。
     */
    private boolean doInput(UiAccessibilityService service, JSONObject step, JSONObject stepResult) throws Exception {
        String value = step.optString("text", "");
        boolean append = step.optBoolean("append", false);
        JSONObject target = step.optJSONObject("target");
        UiSelector selector;
        if (target != null) {
            // 定位与写入文本分离：target 子对象纯用于定位
            selector = buildSelector(target);
        } else {
            // 无 target 时，text 是待写入内容，不能拿它当匹配条件
            JSONObject locateOnly = new JSONObject();
            locateOnly.put("resourceId", step.optString("resourceId", ""));
            locateOnly.put("contentDesc", step.optString("contentDesc", ""));
            locateOnly.put("className", step.optString("className", ""));
            if (step.has("index")) {
                locateOnly.put("index", step.optInt("index", 0));
            }
            selector = buildSelector(locateOnly);
        }
        if (selector.isEmpty()) {
            stepResult.put("inputOutcome", "定位条件为空：请用 target 子对象或 resourceId/contentDesc/className 指定输入框");
            return false;
        }
        List<UiNode> hits = UiToolSupport.findInCurrent(service, selector);
        if (hits.isEmpty()) {
            return false;
        }
        UiNode node = hits.get(0);
        stepResult.put("target", node.describe());
        String outcome = service.inputText(node, value, append);
        stepResult.put("inputOutcome", outcome);
        return outcome.contains("成功");
    }

    /**
     * 滚动到元素可见。
     */
    private boolean doScrollTo(UiAccessibilityService service, JSONObject step, JSONObject stepResult) throws Exception {
        UiSelector selector = buildSelector(step);
        List<UiNode> hits = UiToolSupport.findInCurrent(service, selector);
        if (hits.isEmpty()) {
            return false;
        }
        UiNode node = hits.get(0);
        stepResult.put("target", node.describe());
        String outcome = service.scrollToVisible(node);
        return outcome.contains("成功");
    }

    /**
     * 选中文件步骤。
     */
    private boolean doSelectFile(UiAccessibilityService service, JSONObject step, JSONObject stepResult) throws Exception {
        String fileName = step.optString("fileName", "");
        int maxScrolls = step.optInt("maxScrolls", 5);
        if (fileName.isEmpty()) {
            return false;
        }
        JSONObject selectorArgs = new JSONObject();
        selectorArgs.put("text", fileName);
        selectorArgs.put("textMode", "contains");
        UiSelector selector = UiToolSupport.parseSelector(selectorArgs);
        for (int i = 0; i <= maxScrolls; i++) {
            List<UiNode> hits = UiToolSupport.findInCurrent(service, selector);
            if (!hits.isEmpty()) {
                UiNode node = hits.get(0);
                stepResult.put("target", node.describe());
                String outcome = service.clickNode(node);
                return outcome.contains("成功");
            }
            if (i == maxScrolls) {
                break;
            }
            if (!service.scrollContainer(true).contains("成功")) {
                break;
            }
            UiAccessibilityService.sleepMs(500);
        }
        return false;
    }

    /**
     * 从步骤 JSON 构造选择器。
     */
    private UiSelector buildSelector(JSONObject step) throws Exception {
        JSONObject args = new JSONObject();
        args.put("text", step.optString("text", ""));
        args.put("resourceId", step.optString("resourceId", ""));
        args.put("contentDesc", step.optString("contentDesc", ""));
        args.put("className", step.optString("className", ""));
        args.put("textMode", step.optString("textMode", "exact"));
        if (step.has("index")) {
            args.put("index", step.optInt("index", 0));
        }
        return UiToolSupport.parseSelector(args);
    }

    /**
     * 全局动作名 → 系统常量。
     */
    private int mapGlobal(String action) {
        if ("back".equalsIgnoreCase(action)) {
            return android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK;
        }
        if ("home".equalsIgnoreCase(action)) {
            return android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME;
        }
        if ("recents".equalsIgnoreCase(action)) {
            return android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_RECENTS;
        }
        if ("notifications".equalsIgnoreCase(action)) {
            return android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS;
        }
        return -1;
    }

    /**
     * 取当前界面元素摘要（失败现场证据）。
     */
    private JSONArray currentElements(UiAccessibilityService service) {
        try {
            List<UiNode> nodes = service.collectNodes();
            JSONArray out = new JSONArray();
            int count = 0;
            for (UiNode node : nodes) {
                if (!node.text.isEmpty() || node.clickable) {
                    if (count++ >= 40) {
                        break;
                    }
                    JSONObject item = new JSONObject();
                    item.put("class", node.className);
                    item.put("text", node.text);
                    item.put("resourceId", node.resourceId);
                    item.put("bounds", node.bounds);
                    item.put("clickable", node.clickable);
                    out.put(item);
                }
            }
            return out;
        }
        catch (Exception e) {
            return new JSONArray();
        }
    }

    @Override
    public String getDefaultSystemPromptEnhancement() {
        return "当需要在界面上执行一串固定操作（如「点发布 → 选视频 → 填文案 → 提交 → 等成功提示」）时，\\n" +
            "用 runUiScript 一次性描述整个流程，比逐个调用 clickUiElement / inputUiText 更高效可靠。\\n" +
            "每步都可带 text / resourceId / contentDesc / className 定位，textMode 可设 contains 模糊匹配。\\n" +
            "失败时会返回失败步骤索引与现场元素摘要，便于调整后重试。";
    }
}