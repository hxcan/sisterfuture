package com.stupidbeauty.sisterfuture.accessibility;

import java.util.ArrayList;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * UiNodeDumper —— 探针序列化与元素查找核心（纯逻辑层）
 *
 * T1 #985904850752 —— 无障碍套件核心能力
 *
 * ⚠️ 本文件是 L1 与 L2 的「探针格式唯一真源」：
 *   两处拷贝同一份文件，保证 dumpUiHierarchy 输出 JSON 结构完全一致，
 *   姐姐用任一侧的探针数据都能交叉指导另一侧的开发。
 *
 * 输出结构：
 * {
 *   "packageName": "com.xyong.gchat",
 *   "capturedAt": 1798589300000,
 *   "screenSize": {"width":1080,"height":2400},
 *   "nodeCount": 42,
 *   "clickableCount": 8,
 *   "isSelfDrawn": false,          // 疑似自绘/Flutter 的信号（节点极少但可点热区多）
 *   "nodes": [ ... ]
 * }
 */
public class UiNodeDumper
{
  /** 自绘/Flutter 判定的节点数下限：节点少于该值但有可点热区，视为疑似自绘 */
  public static final int SELF_DRAWN_NODE_THRESHOLD = 20;

  /**
   * 把节点列表序列化为探针 JSON。
   *
   * @param packageName 前台应用包名
   * @param screenWidth  屏幕宽
   * @param screenHeight 屏幕高
   * @param nodes       已抽取的节点列表
   */
  public static JSONObject dump(String packageName, int screenWidth, int screenHeight, List<UiNode> nodes)
  {
    JSONObject root = new JSONObject();
    try
    {
      root.put("packageName", packageName == null ? "" : packageName);
      root.put("capturedAt", System.currentTimeMillis());
      root.put("screenSize", new JSONObject()
        .put("width", screenWidth)
        .put("height", screenHeight));

      int clickableCount = 0;
      for (UiNode node : nodes)
      {
        if (node.clickable)
        {
          clickableCount++;
        }
      }
      root.put("nodeCount", nodes.size());
      root.put("clickableCount", clickableCount);

      // 疑似自绘信号：节点极少但仍有可点元素 → 无障碍读不到真实结构
      boolean suspectedSelfDrawn = nodes.size() < SELF_DRAWN_NODE_THRESHOLD && clickableCount > 0;
      root.put("suspectedSelfDrawn", suspectedSelfDrawn);

      JSONArray array = new JSONArray();
      int index = 0;
      for (UiNode node : nodes)
      {
        array.put(toJson(node, index));
        index++;
      }
      root.put("nodes", array);
    }
    catch (JSONException e)
    {
      try
      {
        root.put("error", "JSON 构建失败: " + e.getMessage());
      }
      catch (JSONException ignored)
      {
        // 忽略
      }
    }
    return root;
  }

  /**
   * 单个节点转 JSON。
   */
  public static JSONObject toJson(UiNode node, int index) throws JSONException
  {
    JSONObject json = new JSONObject();
    json.put("index", index);
    json.put("class", node.className);
    json.put("text", node.text);
    json.put("resourceId", node.resourceId);
    json.put("contentDesc", node.contentDesc);
    json.put("packageName", node.packageName);
    json.put("bounds", node.bounds);
    json.put("clickable", node.clickable);
    json.put("enabled", node.enabled);
    json.put("checkable", node.checkable);
    json.put("checked", node.checked);
    json.put("focused", node.focused);
    json.put("selected", node.selected);
    json.put("visibleToUser", node.visibleToUser);
    json.put("depth", node.depth);
    json.put("path", node.path);
    json.put("childIndex", node.childIndex);
    return json;
  }

  /**
   * 在节点列表中按选择器查找候选。
   *
   * @param nodes    节点列表
   * @param selector 选择器
   * @return 命中节点列表（按列表顺序）
   */
  public static List<UiNode> find(List<UiNode> nodes, UiSelector selector)
  {
    List<UiNode> hits = new ArrayList<>();
    for (UiNode node : nodes)
    {
      if (node.matches(selector))
      {
        hits.add(node);
      }
    }
    // index 语义：在「命中候选」中的下标，不是全列表下标
    if (selector.hasIndex)
    {
      if (selector.index >= 0 && selector.index < hits.size())
      {
        List<UiNode> single = new ArrayList<>();
        single.add(hits.get(selector.index));
        return single;
      }
      return new ArrayList<>();
    }
    return hits;
  }

  /**
   * 列出所有可点击的节点（用于生成「可点热区」，供自绘 UI 降级路径使用）。
   */
  public static List<UiNode> clickableNodes(List<UiNode> nodes)
  {
    List<UiNode> hits = new ArrayList<>();
    for (UiNode node : nodes)
    {
      if (node.clickable && node.visibleToUser)
      {
        hits.add(node);
      }
    }
    return hits;
  }

  /**
   * 把候选列表转成便于模型阅读的摘要（避免返回全量 JSON 撑爆上下文）。
   */
  public static JSONArray summarize(List<UiNode> hits) throws JSONException
  {
    JSONArray array = new JSONArray();
    int index = 0;
    for (UiNode node : hits)
    {
      JSONObject item = new JSONObject();
      item.put("index", index);
      item.put("class", node.className);
      item.put("text", node.text);
      item.put("resourceId", node.resourceId);
      item.put("contentDesc", node.contentDesc);
      item.put("bounds", node.bounds);
      item.put("clickable", node.clickable);
      item.put("enabled", node.enabled);
      item.put("path", node.path);
      array.put(item);
      index++;
    }
    return array;
  }
}