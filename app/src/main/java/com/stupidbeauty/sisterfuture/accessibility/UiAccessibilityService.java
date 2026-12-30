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
  /**
   * ⭐ 按层级路径重新定位 AccessibilityNodeInfo。
   *
   * UiNode 是抽象描述（不含系统句柄），执行动作时需据此找回真实节点。
   * path 形如 "0/2/5"，由 collectNodes 生成。
   *
   * ⚠️ 下标计数必须与 collectInto 的遍历顺序一致（先子后父）。
   *
   * @return 找到的节点（调用方负责 recycle）；找不到返回 null
   */
  public AccessibilityNodeInfo findByPath(String path)
  {
    if (path == null || path.isEmpty())
    {
      return null;
    }
    AccessibilityNodeInfo root = getRootInActiveWindow();
    if (root == null)
    {
      return null;
    }
    try
    {
      String[] segments = path.split("/");
      AccessibilityNodeInfo current = root;
      for (int i = 1; i < segments.length; i++)
      {
        int index;
        try
        {
          index = Integer.parseInt(segments[i]);
        }
        catch (NumberFormatException e)
        {
          return null;
        }
        AccessibilityNodeInfo next = null;
        int childCount = current.getChildCount();
        int realIndex = 0;
        for (int c = 0; c < childCount; c++)
        {
          AccessibilityNodeInfo child = current.getChild(c);
          if (child == null)
          {
            continue;
          }
          try
          {
            int consumed = countSubtree(child);
            if (realIndex == index)
            {
              next = AccessibilityNodeInfo.obtain(child);
              break;
            }
            realIndex += consumed;
          }
          finally
          {
            child.recycle();
          }
        }
        if (next == null)
        {
          return null;
        }
        if (current != root)
        {
          current.recycle();
        }
        current = next;
      }
      return current;
    }
    finally
    {
      if (root != null)
      {
        root.recycle();
      }
    }
  }

  /**
   * 统计某节点在 collectNodes 输出中占用的下标数量（含自身与所有子孙）。
   * ⚠️ 必须与 collectInto 的「先子后父」写入顺序一致。
   */
  private int countSubtree(AccessibilityNodeInfo info)
  {
    if (info == null)
    {
      return 0;
    }
    int count = 1;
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
        count += countSubtree(child);
      }
      finally
      {
        child.recycle();
      }
    }
    return count;
  }

  /**
   * ⭐ 点击元素。优先 performClick，失败降级为坐标手势点击。
   *
   * @return 操作结果描述
   */
  public String clickNode(UiNode target)
  {
    if (target == null)
    {
      return "元素为空";
    }
    AccessibilityNodeInfo info = findByPath(target.path);
    if (info == null)
    {
      return "未能按路径 " + target.path + " 重新定位到元素（界面可能已变化）";
    }
    try
    {
      if (info.isClickable() && info.performAction(AccessibilityNodeInfo.ACTION_CLICK))
      {
        return "performClick 成功";
      }
      Rect bounds = new Rect();
      info.getBoundsInScreen(bounds);
      if (bounds.width() <= 0 || bounds.height() <= 0)
      {
        return "元素不可点击且无有效坐标";
      }
      float x = bounds.centerX();
      float y = bounds.centerY();
      Path tapPath = new Path();
      tapPath.moveTo(x, y);
      GestureDescription gesture = new GestureDescription.Builder()
        .addStroke(new GestureDescription.StrokeDescription(
          tapPath, 0, 60))
        .build();
      if (dispatchGesture(gesture, null, null))
      {
        return "坐标点击成功 (" + (int) x + "," + (int) y + ")";
      }
      return "坐标点击手势分发失败";
    }
    finally
    {
      if (info != null)
      {
        info.recycle();
      }
    }
  }

  /**
   * ⭐ 设置元素文本。
   *
   * @param append true = 追加到现有文本；false = 直接写入
   */
  public String inputText(UiNode target, String text, boolean append)
  {
    if (target == null)
    {
      return "元素为空";
    }
    if (text == null)
    {
      return "待输入文本为空";
    }
    AccessibilityNodeInfo info = findByPath(target.path);
    if (info == null)
    {
      return "未能按路径 " + target.path + " 重新定位到元素（界面可能已变化）";
    }
    try
    {
      Bundle args = new Bundle();
      args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
      if (info.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args))
      {
        return "ACTION_SET_TEXT 成功";
      }
      return "元素不支持设置文本（可能不是可编辑控件）";
    }
    finally
    {
      if (info != null)
      {
        info.recycle();
      }
    }
  }

  /**
   * ⭐ 让元素滚动到可见。
   */
  public String scrollToVisible(UiNode target)
  {
    if (target == null)
    {
      return "元素为空";
    }
    AccessibilityNodeInfo info = findByPath(target.path);
    if (info == null)
    {
      return "未能按路径 " + target.path + " 重新定位到元素（界面可能已变化）";
    }
    try
    {
      // ⚠️ AccessibilityNodeInfo 无 ACTION_SCROLL_TO_VISIBLE 常量，
      //    改为向前滚动以把目标元素带进可视区域。
      if (info.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD))
      {
        return "滚动到可见成功";
      }
    }
    finally
    {
      if (info != null)
      {
        info.recycle();
      }
    }
  }

  /**
   * ⭐ 向前 / 向后滚动当前可滚动容器。
   *
   * @param forward true = 向下滚（看更靠后内容）
   */
  public String scrollContainer(boolean forward)
  {
    AccessibilityNodeInfo root = getRootInActiveWindow();
    if (root == null)
    {
      return "无法获取当前窗口";
    }
    try
    {
      AccessibilityNodeInfo scrollable = findScrollable(root);
      if (scrollable == null)
      {
        return "当前界面没有可滚动容器";
      }
      try
      {
        int action = forward
            ? AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
            : AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD;
        if (scrollable.performAction(action))
        {
          return (forward ? "向下" : "向上") + "滚动成功";
        }
        return "滚动动作未被容器接受";
      }
      finally
      {
        if (scrollable != null)
        {
          scrollable.recycle();
        }
      }
    }
    finally
    {
      if (root != null)
      {
        root.recycle();
      }
    }
  }

  /**
   * 深度优先查找第一个可滚动容器。
   */
  private AccessibilityNodeInfo findScrollable(AccessibilityNodeInfo info)
  {
    if (info == null)
    {
      return null;
    }
    if (info.isScrollable())
    {
      return AccessibilityNodeInfo.obtain(info);
    }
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
        AccessibilityNodeInfo found = findScrollable(child);
        if (found != null)
        {
          return found;
        }
      }
      finally
      {
        child.recycle();
      }
    }
    return null;
  }

  /**
   * ⭐ 执行全局动作（返回 / Home / 最近任务 / 通知栏）。
   */
  public boolean execGlobalAction(int actionId)
  {
    return super.performGlobalAction(actionId);
  }

  /**
   * 执行全局动作（带完成回调）。
   */
  public boolean execGlobalAction(int actionId, AccessibilityService.GestureResultCallback callback)
  {
    return super.performGlobalAction(actionId, callback, null);
  }

  /**
   * ⭐ 在指定坐标执行一次点击手势（自绘 UI 降级路径用）。
   */
  public boolean tapAt(int x, int y)
  {
    Path path = new Path();
    path.moveTo(x, y);
    GestureDescription gesture = new GestureDescription.Builder()
      .addStroke(new GestureDescription.StrokeDescription(path, 0, 60))
      .build();
    return dispatchGesture(gesture, null, null);
  }

  /**
   * ⭐ 在指定坐标执行一次滑动（自绘 UI 降级路径用）。
   */
  public boolean swipeAt(int fromX, int fromY, int toX, int toY, long durationMs)
  {
    Path path = new Path();
    path.moveTo(fromX, fromY);
    path.lineTo(toX, toY);
    GestureDescription gesture = new GestureDescription.Builder()
      .addStroke(new GestureDescription.StrokeDescription(path, 0, durationMs))
      .build();
    return dispatchGesture(gesture, null, null);
  }

  /**
   * ⭐ 等待指定毫秒（供脚本步骤使用）。
   */
  public static void sleepMs(long ms)
  {
    try
    {
      Thread.sleep(Math.max(0, ms));
    }
    catch (InterruptedException e)
    {
      Thread.currentThread().interrupt();
    }
  }

}