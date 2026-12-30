package com.stupidbeauty.sisterfuture.accessibility;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Bundle;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.json.JSONObject;

/**
 * UiAccessibilityService —— 无障碍套件的服务端（Android 侧）
 *
 * T1 #985904850752 —— 无障碍套件核心能力
 *
 * 职责：
 *   1. 持有系统无障碍句柄，供各 Tool 静态调用
 *   2. 从 AccessibilityNodeInfo 抽取 UiNode 列表（Android 依赖部分）
 *   3. 提供点击 / 输入 / 滚动 / 全局动作的底层执行
 *   4. 探针产物落盘
 *
 * ⚠️ 本类依赖 Android Context，**不可**被 L2 拷贝；L2 只拷贝 UiSelector / UiNode /
 *   UiNodeDumper 三个纯逻辑类。
 */
public class UiAccessibilityService extends AccessibilityService
{
  private static final String TAG = "UiAccessibilityService";

  /** 当前实例，未启用时为 null */
  private static volatile UiAccessibilityService instance = null;

  /** 探针产物输出目录 */
  public static final String PROBE_DIR = "/sdcard/Download/a11y_probe";

  /**
   * 获取当前服务实例（未启用无障碍时返回 null）。
   */
  public static UiAccessibilityService getInstance()
  {
    return instance;
  }

  /**
   * 无障碍是否已启用。
   */
  public static boolean isEnabled()
  {
    return instance != null;
  }

  @Override
  protected void onServiceConnected()
  {
    super.onServiceConnected();
    instance = this;
    Log.i(TAG, "无障碍服务已连接");
  }

  @Override
  public void onDestroy()
  {
    instance = null;
    super.onDestroy();
    Log.i(TAG, "无障碍服务已断开");
  }

  @Override
  public void onAccessibilityEvent(AccessibilityEvent event)
  {
    // 当前不做事件驱动的自动动作；保留以满足服务声明要求
  }

  @Override
  public void onInterrupt()
  {
    // 空实现
  }

  /**
   * ⭐ 抽取当前界面的节点列表。
   *
   * @return 节点列表；无法获取时返回空列表
   */
  public List<UiNode> collectNodes()
  {
    List<UiNode> nodes = new ArrayList<>();
    AccessibilityNodeInfo root = getRootInActiveWindow();
    if (root == null)
    {
      return nodes;
    }
    try
    {
      collectInto(root, nodes, 0, "0");
    }
    finally
    {
      root.recycle();
    }
    return nodes;
  }

  /**
   * 递归抽取节点树。
   */
  private void collectInto(AccessibilityNodeInfo info, List<UiNode> out, int depth, String parentPath)
  {
    if (info == null)
    {
      return;
    }
    UiNode node = new UiNode();
    node.className = info.getClassName() == null ? "" : info.getClassName().toString();
    node.text = info.getText() == null ? "" : info.getText().toString();
    node.resourceId = info.getViewIdResourceName() == null ? "" : info.getViewIdResourceName();
    node.contentDesc = info.getContentDescription() == null ? "" : info.getContentDescription().toString();
    node.packageName = info.getPackageName() == null ? "" : info.getPackageName().toString();
    node.clickable = info.isClickable();
    node.enabled = info.isEnabled();
    node.checkable = info.isCheckable();
    node.checked = info.isChecked();
    node.focused = info.isFocused();
    node.selected = info.isSelected();
    node.visibleToUser = info.isVisibleToUser();
    node.depth = depth;
    node.path = parentPath;

    Rect bounds = new Rect();
    info.getBoundsInScreen(bounds);
    node.bounds = "[" + bounds.left + "," + bounds.top + "][" + bounds.right + "," + bounds.bottom + "]";

    int childIndex = 0;
    int childCount = info.getChildCount();
    for (int i = 0; i < childCount; i++)
    {
      AccessibilityNodeInfo child = info.getChild(i);
      if (child == null)
      {
        continue;
      }
      try
      {
        UiNode childNode = new UiNode();
        // 先占位，递归时填充
        int currentIndex = out.size();
        out.add(childNode);
        fillNode(child, childNode);
        childNode.depth = depth + 1;
        childNode.path = parentPath + "/" + currentIndex;
        childNode.childIndex = childIndex;
        childIndex++;
        collectInto(child, out, depth + 1, parentPath + "/" + currentIndex);
      }
      finally
      {
        child.recycle();
      }
    }
    out.add(node);
  }

  /**
   * 填充节点字段。
   */
  private void fillNode(AccessibilityNodeInfo info, UiNode node)
  {
    node.className = info.getClassName() == null ? "" : info.getClassName().toString();
    node.text = info.getText() == null ? "" : info.getText().toString();
    node.resourceId = info.getViewIdResourceName() == null ? "" : info.getViewIdResourceName();
    node.contentDesc = info.getContentDescription() == null ? "" : info.getContentDescription().toString();
    node.packageName = info.getPackageName() == null ? "" : info.getPackageName().toString();
    node.clickable = info.isClickable();
    node.enabled = info.isEnabled();
    node.checkable = info.isCheckable();
    node.checked = info.isChecked();
    node.focused = info.isFocused();
    node.selected = info.isSelected();
    node.visibleToUser = info.isVisibleToUser();
    Rect bounds = new Rect();
    info.getBoundsInScreen(bounds);
    node.bounds = "[" + bounds.left + "," + bounds.top + "][" + bounds.right + "," + bounds.bottom + "]";
  }

  /**
   * ⭐ 执行探针：抽取 → 序列化 → 落盘。
   *
   * @param tag 文件名标签
   * @return 探针 JSON
   */
  public JSONObject runProbe(String tag) throws Exception
  {
    List<UiNode> nodes = collectNodes();
    String pkg = nodes.isEmpty() ? "" : nodes.get(0).packageName;
    int width = 0;
    int height = 0;
    if (!nodes.isEmpty())
    {
      width = getResources().getDisplayMetrics().widthPixels;
      height = getResources().getDisplayMetrics().heightPixels;
    }
    JSONObject json = UiNodeDumper.dump(pkg, width, height, nodes);
    String path = saveProbe(json, tag);
    json.put("savedTo", path);
    return json;
  }

  /**
   * 探针 JSON 落盘。
   */
  public String saveProbe(JSONObject json, String tag) throws Exception
  {
    File dir = new File(PROBE_DIR);
    if (!dir.exists() && !dir.mkdirs())
    {
      throw new IllegalStateException("无法创建探针目录: " + PROBE_DIR);
    }
    long ts = System.currentTimeMillis();
    String safeTag = (tag == null || tag.trim().isEmpty()) ? "probe" : tag.replaceAll("[^a-zA-Z0-9_\\-]", "_");
    File file = new File(dir, ts + "_" + safeTag + ".json");
    OutputStreamWriter writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8);
    try
    {
      writer.write(json.toString(2));
    }
    finally
    {
      writer.flush();
      writer.close();
    }
    Log.i(TAG, "探针已落盘: " + file.getAbsolutePath());
    return file.getAbsolutePath();
  }
}