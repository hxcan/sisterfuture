package com.stupidbeauty.sisterfuture.accessibility;

import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * UiSelector —— 选择器匹配核心（纯逻辑层）
 *
 * T1 #985904850752 —— 无障碍套件核心能力
 *
 * ⚠️ 本文件刻意不依赖 Android Context 与 AccessibilityNodeInfo：
 *   只接收「已抽出的字符串字段」，便于 L1（未来姐姐 App）与
 *   L2（多平台视频发布器 App）拷贝同一份文件，保证选择器语义一致。
 *
 * 匹配语义：
 *   - 字段：text / resourceId / contentDesc / className
 *   - 每个字段支持三种模式：exact（默认）/ contains / regex
 *   - 多字段之间为 AND 关系
 *   - 字段为空（null 或空串）视为「不参与匹配」
 */
public class UiSelector
{
  /** 匹配模式 */
  public enum MatchMode
  {
    EXACT, CONTAINS, REGEX
  }

  /** 单字段匹配条件 */
  public static class Field
  {
    public final String value;
    public final MatchMode mode;

    public Field(String value, MatchMode mode)
    {
      this.value = value == null ? "" : value;
      this.mode = mode == null ? MatchMode.EXACT : mode;
    }

    /**
     * 判断候选值是否命中本条件
     */
    public boolean matches(String candidate)
    {
      if (value.isEmpty())
      {
        // 空条件不参与匹配
        return true;
      }
      if (candidate == null)
      {
        return false;
      }
      switch (mode)
      {
        case CONTAINS:
          return candidate.contains(value);
        case REGEX:
          try
          {
            return Pattern.compile(value).matcher(candidate).matches();
          }
          catch (PatternSyntaxException e)
          {
            // 正则非法时降级为字面包含，避免整条链路崩掉
            return candidate.contains(value);
          }
        case EXACT:
        default:
          return value.equals(candidate);
      }
    }
  }

  // ---- 四个匹配字段 ----

  public final Field text;
  public final Field resourceId;
  public final Field contentDesc;
  public final Field className;

  /** 是否指定了 index（候选列表下标） */
  public final boolean hasIndex;
  public final int index;

  /** 是否要求节点可点击 */
  public final boolean requireClickable;

  private UiSelector(Field text, Field resourceId, Field contentDesc, Field className,
                     boolean hasIndex, int index, boolean requireClickable)
  {
    this.text = text;
    this.resourceId = resourceId;
    this.contentDesc = contentDesc;
    this.className = className;
    this.hasIndex = hasIndex;
    this.index = index;
    this.requireClickable = requireClickable;
  }

  /**
   * 构造选择器。
   *
   * @param text             文本匹配条件（可为 null）
   * @param resourceId       resource-id 匹配条件（可为 null）
   * @param contentDesc      content-desc 匹配条件（可为 null）
   * @param className        类名匹配条件（可为 null）
   * @param textMode         文本匹配模式（可为 null → EXACT）
   * @param idMode           resourceId 匹配模式（可为 null → EXACT）
   * @param descMode         contentDesc 匹配模式（可为 null → EXACT）
   * @param classMode        类名匹配模式（可为 null → EXACT）
   * @param hasIndex         是否使用 index
   * @param index            候选列表下标
   * @param requireClickable 是否要求节点 clickable
   */
  public static UiSelector of(String text, String resourceId, String contentDesc, String className,
                              MatchMode textMode, MatchMode idMode, MatchMode descMode, MatchMode classMode,
                              boolean hasIndex, int index, boolean requireClickable)
  {
    return new UiSelector(
      new Field(text, textMode),
      new Field(resourceId, idMode),
      new Field(contentDesc, descMode),
      new Field(className, classMode),
      hasIndex, index, requireClickable);
  }

  /**
   * 便捷构造：只按文本精确匹配。
   */
  public static UiSelector byText(String text)
  {
    return of(text, null, null, null, null, null, null, null, false, 0, false);
  }

  /**
   * 便捷构造：只按 resourceId 精确匹配。
   */
  public static UiSelector byResourceId(String resourceId)
  {
    return of(null, resourceId, null, null, null, null, null, null, false, 0, false);
  }

  /**
   * 判断一个候选节点是否命中。
   *
   * @param nodeText         节点文本
   * @param nodeResourceId   节点 resource-id
   * @param nodeContentDesc  节点 content-desc
   * @param nodeClassName    节点类名
   * @param nodeClickable    节点是否可点击
   */
  public boolean matches(String nodeText, String nodeResourceId, String nodeContentDesc,
                         String nodeClassName, boolean nodeClickable)
  {
    if (requireClickable && !nodeClickable)
    {
      return false;
    }
    return text.matches(nodeText)
      && resourceId.matches(nodeResourceId)
      && contentDesc.matches(nodeContentDesc)
      && className.matches(nodeClassName);
  }

  /**
   * 本选择器是否为空（未指定任何匹配条件）。
   */
  public boolean isEmpty()
  {
    return text.value.isEmpty() && resourceId.value.isEmpty()
      && contentDesc.value.isEmpty() && className.value.isEmpty() && !hasIndex;
  }

  /**
   * 序列化为 JSON 友好的字符串形式（用于日志与调试）。
   */
  @Override
  public String toString()
  {
    StringBuilder sb = new StringBuilder("UiSelector{");
    if (!text.value.isEmpty())
    {
      sb.append("text=").append(text.value).append("(").append(text.mode).append(")");
    }
    if (!resourceId.value.isEmpty())
    {
      sb.append(",resourceId=").append(resourceId.value).append("(").append(resourceId.mode).append(")");
    }
    if (!contentDesc.value.isEmpty())
    {
      sb.append(",contentDesc=").append(contentDesc.value).append("(").append(contentDesc.mode).append(")");
    }
    if (!className.value.isEmpty())
    {
      sb.append(",className=").append(className.value).append("(").append(className.mode).append(")");
    }
    if (hasIndex)
    {
      sb.append(",index=").append(index);
    }
    if (requireClickable)
    {
      sb.append(",requireClickable=true");
    }
    return sb.append("}").toString();
  }
}