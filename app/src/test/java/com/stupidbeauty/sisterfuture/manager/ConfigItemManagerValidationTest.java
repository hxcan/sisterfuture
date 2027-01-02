package com.stupidbeauty.sisterfuture.manager;

import org.junit.Test;
import static org.junit.Assert.*;


/**
 * ConfigItemManager 纯静态校验逻辑测试（Redmine #979911781122）。
 * 持久化读写依赖 Android SharedPreferences，由真机验收覆盖（父任务 #979248870642）。
 */
public class ConfigItemManagerValidationTest
{
  @Test public void firstItemRegisteredWithLegacyDefault()
  {
    ConfigItemManager.ConfigItem item =
      ConfigItemManager.getDefinition(ConfigItemManager.KEY_MAX_CONSECUTIVE_TOOL_CALLS);
    assertNotNull(item);
    assertEquals("int", item.type);
    // 默认值必须与原 SisterFutureActivity.MAX_TOOL_CALL_HOPS = 8 一致（零回归）。
    assertEquals(8, item.defaultValue);
    assertEquals(1, item.min);
    assertEquals(100, item.max);
    assertNotNull(item.description);
    assertFalse(item.description.isEmpty());
  }

  @Test public void acceptsValuesWithinRange()
  {
    String key = ConfigItemManager.KEY_MAX_CONSECUTIVE_TOOL_CALLS;
    assertNull(ConfigItemManager.validateInt(key, 1));
    assertNull(ConfigItemManager.validateInt(key, 8));
    assertNull(ConfigItemManager.validateInt(key, 20));
    assertNull(ConfigItemManager.validateInt(key, 100));
  }

  @Test public void rejectsOutOfRangeValuesWithReadableMessage()
  {
    String key = ConfigItemManager.KEY_MAX_CONSECUTIVE_TOOL_CALLS;
    String low = ConfigItemManager.validateInt(key, 0);
    assertNotNull(low);
    assertTrue(low.contains("1~100"));
    String high = ConfigItemManager.validateInt(key, 101);
    assertNotNull(high);
    assertTrue(high.contains("越界"));
  }

  @Test public void rejectsUnknownKey()
  {
    assertNull(ConfigItemManager.getDefinition("no_such_key"));
    assertNull(ConfigItemManager.getDefinition(null));
    String error = ConfigItemManager.validateInt("no_such_key", 5);
    assertNotNull(error);
    assertTrue(error.contains("未知配置项"));
  }

  @Test public void registryIsReadOnlyAndContainsExpectedItems()
  {
    // 新增 http_read_timeout_seconds 与 thinking_enabled 后，注册表包含 3 个配置项
    assertEquals(3, ConfigItemManager.getRegistry().size());
    
    // 验证新增的超时配置项存在且正确
    ConfigItemManager.ConfigItem timeoutItem =
      ConfigItemManager.getDefinition(ConfigItemManager.KEY_HTTP_READ_TIMEOUT_SECONDS);
    assertNotNull(timeoutItem);
    assertEquals("int", timeoutItem.type);
    assertEquals(60, timeoutItem.defaultValue);
    assertEquals(10, timeoutItem.min);
    assertEquals(600, timeoutItem.max);
    assertNotNull(timeoutItem.description);
    assertFalse(timeoutItem.description.isEmpty());

    // #987094634729：验证思考开关配置项存在且正确（默认启用思考，零回归）
    ConfigItemManager.ConfigItem thinkingItem =
      ConfigItemManager.getDefinition(ConfigItemManager.KEY_THINKING_ENABLED);
    assertNotNull(thinkingItem);
    assertEquals("boolean", thinkingItem.type);
    assertTrue(thinkingItem.defaultBooleanValue);
    assertNotNull(thinkingItem.description);
    assertFalse(thinkingItem.description.isEmpty());
    
    try
    {
      ConfigItemManager.getRegistry().clear();
      fail("注册表应不可修改");
    }
    catch (UnsupportedOperationException expected)
    {
      // 预期：不可变 Map。
    }
  }
}