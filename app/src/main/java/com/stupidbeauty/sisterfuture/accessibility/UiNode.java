package com.stupidbeauty.sisterfuture.accessibility;

/**
 * UiNode —— 单个界面节点的抽象描述（纯逻辑层）
 *
 * T1 #985904850752 —— 无障碍套件核心能力
 *
 * ⚠️ 刻意不依赖 AccessibilityNodeInfo：Android 侧先把节点抽成本结构，
 *   再交给本类做序列化与匹配。L1 与 L2 拷贝同一份文件，保证探针输出格式一致。
 */
public class UiNode
{
  /** 类名，如 android.widget.TextView */
  public String className = "";
  /** 节点文本 */
  public String text = "";
  /** resource-id */
  public String resourceId = "";
  /** content-desc */
  public String contentDesc = "";
  /** 包名 */
  public String packageName = "";
  /** 屏幕坐标，格式 [left,top][right,bottom] */
  public String bounds = "";
  public boolean clickable = false;
  public boolean enabled = true;
  public boolean checkable = false;
  public boolean checked = false;
  public boolean focused = false;
  public boolean selected = false;
  public boolean visibleToUser = true;
  /** 层级深度，根为 0 */
  public int depth = 0;
  /** 层级路径，如 0/2/5 */
  public String path = "";
  /** 在父节点 children 中的下标 */
  public int childIndex = 0;

  /**
   * 用选择器判断本节点是否命中。
   */
  public boolean matches(UiSelector selector)
  {
    return selector.matches(text, resourceId, contentDesc, className, clickable);
  }

  /**
   * 提取用于日志的简短描述。
   */
  public String describe()
  {
    String label = !text.isEmpty() ? text : (!contentDesc.isEmpty() ? contentDesc : className);
    return className + "[" + label + "]@" + bounds + (clickable ? " (clickable)" : "");
  }
}