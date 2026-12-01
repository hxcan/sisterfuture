package com.stupidbeauty.sisterfuture.utils;

import org.json.JSONObject;
import org.json.JSONArray;
import org.json.JSONException;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import android.os.Environment;
import android.util.Log;

/**
 * 通用工具结果截断器
 * 防止超大工具返回体撑爆上下文
 * 
 * 策略：
 * 1. 整个 result 超限 → 替换为标准结构（status=truncated + preview_head/tail + full_path）
 * 2. attachments 原样保留
 * 3. 全文落盘，可按需回读
 * 
 * @author 未来姐姐
 * @since 2026-12-01
 */
public class ToolResultLimiter {
    
    private static final String TAG = "ToolResultLimiter";
    
    /** 默认最大字符数：256KB */
    public static final int DEFAULT_MAX_CHARS = 262144;
    
    /** 头部保留字符数：8KB */
    private static final int HEAD_SIZE = 8192;
    
    /** 尾部保留字符数：4KB */
    private static final int TAIL_SIZE = 4096;
    
    /**
     * 截断工具结果（使用默认阈值 256KB）
     * @param result 原始工具返回的 JSONObject
     * @param toolName 工具名称
     * @return 截断后的 JSONObject（可能是原对象，也可能是新构造的截断结构）
     */
    public static JSONObject limit(JSONObject result, String toolName) {
        return limit(result, toolName, DEFAULT_MAX_CHARS);
    }
    
    /**
     * 截断工具结果（可配置阈值）
     * @param result 原始工具返回的 JSONObject
     * @param toolName 工具名称
     * @param maxChars 最大字符数阈值
     * @return 截断后的 JSONObject
     */
    public static JSONObject limit(JSONObject result, String toolName, int maxChars) {
        if (result == null) {
            return null;
        }
        
        String fullJson = result.toString();
        int originalLength = fullJson.length();
        
        // 没超限，原样返回
        if (originalLength <= maxChars) {
            Log.d(TAG, "✅ [LIMIT] 工具结果未超限 | tool=" + toolName + " | length=" + originalLength);
            return result;
        }
        
        // 超限了，构造截断结构
        Log.w(TAG, "⚠️ [LIMIT] 工具结果超限，开始截断 | tool=" + toolName 
            + " | originalLength=" + originalLength + " | maxChars=" + maxChars);
        
        JSONObject limited = new JSONObject();
        try {
            limited.put("status", "truncated");
            limited.put("tool_name", toolName);
            limited.put("original_length", originalLength);
            limited.put("max_allowed", maxChars);
            
            // 头尾截断
            int headSize = Math.min(HEAD_SIZE, originalLength / 2);
            int tailSize = Math.min(TAIL_SIZE, originalLength / 4);
            
            limited.put("preview_head", fullJson.substring(0, headSize));
            limited.put("preview_tail", fullJson.substring(fullJson.length() - tailSize));
            
            // 全文落盘
            String path = saveToFile(fullJson, toolName);
            if (path != null) {
                limited.put("full_path", path);
            }
            
            // 保留 attachments（如果存在）
            if (result.has("attachments")) {
                limited.put("attachments", result.optJSONArray("attachments"));
            }
            
            // 保留其他关键字段（如果存在）
            preserveKeyField(result, limited, "file_saved");
            preserveKeyField(result, limited, "phone_path");
            preserveKeyField(result, limited, "file_size");
            preserveKeyField(result, limited, "success");
            preserveKeyField(result, limited, "message");
            preserveKeyField(result, limited, "error");
            preserveKeyField(result, limited, "warning");
            preserveKeyField(result, limited, "next_step_hint");
            preserveKeyField(result, limited, "operation_log");
            preserveKeyField(result, limited, "original_line_count");
            preserveKeyField(result, limited, "final_line_count");
            
        } catch (JSONException e) {
            Log.e(TAG, "❌ [LIMIT] 构造截断结构失败", e);
            // 失败时返回一个简化的截断结构
            try {
                limited = new JSONObject();
                limited.put("status", "truncated");
                limited.put("tool_name", toolName);
                limited.put("original_length", originalLength);
                limited.put("error", "截断处理失败: " + e.getMessage());
            } catch (Exception e2) {
                // 极端情况，返回空对象
                limited = new JSONObject();
            }
        }
        
        Log.i(TAG, "✅ [LIMIT] 截断完成 | tool=" + toolName 
            + " | original=" + originalLength + " | limited=" + limited.toString().length());
        
        return limited;
    }
    
    /**
     * 保留关键字段（如果原对象有）
     */
    private static void preserveKeyField(JSONObject source, JSONObject target, String key) {
        if (source.has(key)) {
            try {
                target.put(key, source.opt(key));
            } catch (JSONException ignored) {
                // 忽略
            }
        }
    }
    
    /**
     * 将全文保存到文件
     * @param content 完整内容
     * @param toolName 工具名称（用于生成文件名）
     * @return 文件路径，失败返回 null
     */
    private static String saveToFile(String content, String toolName) {
        try {
            // 保存到 Download/sf_temp/ 目录
            File dir = new File(Environment.getExternalStorageDirectory(), "Download/sf_temp");
            if (!dir.exists()) {
                if (!dir.mkdirs()) {
                    Log.w(TAG, "⚠️ [LIMIT] 无法创建目录: " + dir.getAbsolutePath());
                }
            }
            
            // 生成文件名：tool_时间戳.txt
            String safeToolName = toolName.replaceAll("[^a-zA-Z0-9_-]", "_");
            String fileName = safeToolName + "_" + System.currentTimeMillis() + ".txt";
            File file = new File(dir, fileName);
            
            FileWriter writer = new FileWriter(file);
            writer.write(content);
            writer.close();
            
            Log.d(TAG, "✅ [LIMIT] 全文已落盘 | path=" + file.getAbsolutePath() + " | size=" + content.length());
            return file.getAbsolutePath();
            
        } catch (IOException e) {
            Log.e(TAG, "❌ [LIMIT] 落盘失败", e);
            return null;
        }
    }
    
    /**
     * 检查工具结果是否被截断
     * @param result 工具结果
     * @return 是否被截断
     */
    public static boolean isTruncated(JSONObject result) {
        if (result == null) return false;
        return "truncated".equals(result.optString("status", ""));
    }
    
    /**
     * 获取原始长度（如果被截断）
     * @param result 工具结果
     * @return 原始长度，未截断返回 -1
     */
    public static int getOriginalLength(JSONObject result) {
        if (result == null) return -1;
        return result.optInt("original_length", -1);
    }
    
    /**
     * 获取全文路径（如果被截断）
     * @param result 工具结果
     * @return 全文路径，未截断或无路径返回 null
     */
    public static String getFullPath(JSONObject result) {
        if (result == null) return null;
        String path = result.optString("full_path", "");
        return path.isEmpty() ? null : path;
    }
}
