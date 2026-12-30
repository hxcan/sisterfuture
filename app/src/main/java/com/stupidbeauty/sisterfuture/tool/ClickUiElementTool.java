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
 * 界面元素点击工具（T1 #985904850752 —— 无障碍套件 8 个通用工具之 3）
 *
 * 按选择器找到元素并点击。
 * 优先 performClick（语义正确），失败降级为坐标手势点击。
 */
public class ClickUiElementTool implements Tool {
    private static final String TAG = "ClickUiElementTool";
    private final Context context;

    public ClickUiElementTool(Context context) {
        this.context = context;
    }

    @Override
    public String getName() {
        return "clickUiElement";
    }

    @Override
    public JSONObject getDefinition() {
        try {
            JSONObject functionDef = new JSONObject();
            functionDef.put("name", "clickUiElement");
            functionDef.put("description", "点击界面上的元素。先按选择器定位，再执行点击。\\n" +
                "若元素不可点击，会自动降级为坐标点击。\\n" +
                "需要无障碍权限。");

            JSONObject parameters = new JSONObject();
            parameters.put("type", "object");
            parameters.put("properties", UiToolSupport.selectorProperties()
                .put("index", new JSONObject()
                    .put("type", "integer")
                    .put("description", "可选，取命中候选中的第几个（从 0 开始），默认 0。"))
                .put("x", new JSONObject()
                    .put("type", "integer")
                    .put("description", "可选，直接按坐标点击（自绘界面降级路径用），与选择器二选一。"))
                .put("y", new JSONObject()
                    .put("type", "integer")
                    .put("description", "可选，配合 x 使用。"))
                .put("path", new JSONObject()
                    .put("type", "string")
                    .put("description", "可选，按层级路径精确定位（如 0/0/1/2）。用于无 resource-id 且无文本的容器（如底部导航 tab）。路径可从 dumpUiHierarchy / findUiElement 返回的 path 字段取得。"))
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

        // ---- 坐标点击（自绘 UI 降级路径）----
        if (arguments.has("x") && arguments.has("y")) {
            int x = arguments.optInt("x", 0);
            int y = arguments.optInt("y", 0);
            boolean ok = service.tapAt(x, y);
            result.put("status", ok ? "success" : "failed");
            result.put("message", ok ? "坐标点击成功" : "坐标点击手势分发失败");
            result.put("x", x);
            result.put("y", y);
            return result;
        }

        // ---- 按层级路径精确点击（无 id 无文本的容器，如底部导航 tab）----
        String pathArg = arguments.optString("path", "");
        if (!pathArg.isEmpty()) {
            List<UiNode> nodesForPath = service.collectNodes();
            UiNode pathTarget = null;
            for (UiNode n : nodesForPath) {
                if (pathArg.equals(n.path)) {
                    pathTarget = n;
                    break;
                }
            }
            if (pathTarget == null) {
                result.put("status", "failed");
                result.put("message", "未找到路径为 " + pathArg + " 的节点（界面可能已变化，请重新 dumpUiHierarchy）");
                result.put("path", pathArg);
                result.put("totalNodes", nodesForPath.size());
                return result;
            }
            String pathOutcome = service.clickNode(pathTarget);
            result.put("status", pathOutcome.contains("成功") ? "success" : "failed");
            result.put("message", pathOutcome);
            result.put("path", pathArg);
            result.put("clicked", pathTarget.describe());
            return result;
        }

        // ---- 选择器点击 ----
        UiSelector selector = UiToolSupport.parseSelector(arguments);
        if (selector.isEmpty()) {
            throw new IllegalArgumentException("选择器不能为空：请提供 text / resourceId / contentDesc / className 之一，或直接提供 x 与 y 坐标");
        }

        List<UiNode> allNodes = service.collectNodes();
        List<UiNode> hits = UiToolSupport.findInCurrent(service, selector);
        if (hits.isEmpty()) {
            JSONObject notFound = UiToolSupport.notFoundResult(selector, allNodes);
            notFound.put("totalNodes", allNodes.size());
            return notFound;
        }

        // index 已在 parseSelector 里由 UiNodeDumper.find 处理，这里直接取第一个
        UiNode target = hits.get(0);
        String outcome = service.clickNode(target);

        result.put("status", outcome.contains("成功") ? "success" : "failed");
        result.put("message", outcome);
        result.put("selector", selector.toString());
        result.put("hitCount", hits.size());
        result.put("clicked", target.describe());
        JSONArray summary = UiToolSupport.summarizeHits(hits);
        result.put("elements", summary);
        if (hits.size() > 1) {
            result.put("hint", "命中多个元素，已点击第一个。如需指定其他候选，请用 index 参数。");
        }
        return result;
    }

    @Override
    public String getDefaultSystemPromptEnhancement() {
        return "当需要对界面上的某个按钮、列表项、图标执行点击时，调用 clickUiElement。\\n" +
            "先用 findUiElement 或 dumpUiHierarchy 确认选择器，再用它点击。\\n" +
            "对于读不出节点的自绘界面，可直接传 x/y 坐标点击。";
    }
}