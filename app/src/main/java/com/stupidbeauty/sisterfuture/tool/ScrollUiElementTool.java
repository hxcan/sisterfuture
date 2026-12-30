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
 * 界面滚动工具（T1 #985904850752 —— 无障碍套件 8 个通用工具之 5）
 *
 * 三种用法：
 * 1. 指定选择器 → 把该元素滚动到可见
 * 2. 不指定选择器 → 向前/向后翻动当前可滚动容器
 * 3. 指定坐标与距离 → 坐标滑动（自绘 UI 降级路径）
 */
public class ScrollUiElementTool implements Tool {
    private static final String TAG = "ScrollUiElementTool";
    private final Context context;

    public ScrollUiElementTool(Context context) {
        this.context = context;
    }

    @Override
    public String getName() {
        return "scrollUiElement";
    }

    @Override
    public JSONObject getDefinition() {
        try {
            JSONObject functionDef = new JSONObject();
            functionDef.put("name", "scrollUiElement");
            functionDef.put("description", "滚动界面。\\n" +
                "用法一：提供选择器 → 把该元素滚动到可见。\\n" +
                "用法二：不提供选择器 → 向前（down）/向后（up）翻动当前可滚动容器。\\n" +
                "用法三：提供 fromX/fromY/toX/toY → 坐标滑动（自绘界面降级路径）。\\n" +
                "需要无障碍权限。");

            JSONObject parameters = new JSONObject();
            parameters.put("type", "object");
            parameters.put("properties", UiToolSupport.selectorProperties()
                .put("direction", new JSONObject()
                    .put("type", "string")
                    .put("enum", new org.json.JSONArray(new String[]{"down", "up"}))
                    .put("description", "翻动方向，默认 down（向下看更靠后的内容）"))
                .put("index", new JSONObject()
                    .put("type", "integer")
                    .put("description", "可选，取命中候选中的第几个（从 0 开始），默认 0。"))
                .put("fromX", new JSONObject()
                    .put("type", "integer")
                    .put("description", "可选，坐标滑动起点 X（与 fromY/toX/toY 配合）"))
                .put("fromY", new JSONObject()
                    .put("type", "integer")
                    .put("description", "可选，坐标滑动起点 Y"))
                .put("toX", new JSONObject()
                    .put("type", "integer")
                    .put("description", "可选，坐标滑动终点 X"))
                .put("toY", new JSONObject()
                    .put("type", "integer")
                    .put("description", "可选，坐标滑动终点 Y"))
                .put("durationMs", new JSONObject()
                    .put("type", "integer")
                    .put("description", "坐标滑动时长，默认 300 毫秒"))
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

    @Override
    public JSONObject execute(JSONObject arguments) throws Exception {
        UiAccessibilityService service = UiToolSupport.requireService(context);
        if (service == null) {
            return UiToolSupport.permissionDeniedResult(context);
        }

        JSONObject result = new JSONObject();

        // ---- 用法三：坐标滑动 ----
        if (arguments.has("fromX") && arguments.has("fromY")
            && arguments.has("toX") && arguments.has("toY")) {
            int fromX = arguments.optInt("fromX", 0);
            int fromY = arguments.optInt("fromY", 0);
            int toX = arguments.optInt("toX", 0);
            int toY = arguments.optInt("toY", 0);
            long duration = arguments.optInt("durationMs", 300);
            boolean ok = service.swipeAt(fromX, fromY, toX, toY, duration);
            result.put("status", ok ? "success" : "failed");
            result.put("message", ok ? "坐标滑动成功" : "坐标滑动手势分发失败");
            result.put("fromX", fromX);
            result.put("fromY", fromY);
            result.put("toX", toX);
            result.put("toY", toY);
            return result;
        }

        // ---- 用法一：滚动到元素可见 ----
        UiSelector selector = UiToolSupport.parseSelector(arguments);
        if (!selector.isEmpty()) {
            List<UiNode> allNodes = service.collectNodes();
            List<UiNode> hits = UiToolSupport.findInCurrent(service, selector);
            if (hits.isEmpty()) {
                JSONObject notFound = UiToolSupport.notFoundResult(selector, allNodes);
                notFound.put("totalNodes", allNodes.size());
                return notFound;
            }
            UiNode target = hits.get(0);
            String outcome = service.scrollToVisible(target);
            result.put("status", outcome.contains("成功") ? "success" : "failed");
            result.put("message", outcome);
            result.put("selector", selector.toString());
            result.put("target", target.describe());
            result.put("hitCount", hits.size());
            JSONArray summary = UiToolSupport.summarizeHits(hits);
            result.put("elements", summary);
            return result;
        }

        // ---- 用法二：翻动容器 ----
        String direction = arguments.optString("direction", "down");
        boolean forward = !"up".equalsIgnoreCase(direction);
        String outcome = service.scrollContainer(forward);
        result.put("status", outcome.contains("成功") ? "success" : "failed");
        result.put("message", outcome);
        result.put("direction", direction);
        return result;
    }

    @Override
    public String getDefaultSystemPromptEnhancement() {
        return "当需要翻动列表、把某个元素滚动到可见、或滑动界面时，调用 scrollUiElement。\\n" +
            "不提供选择器时默认向下翻一页；需要向上时传 direction=up。\\n" +
            "自绘界面用坐标滑动：fromX/fromY/toX/toY。";
    }
}