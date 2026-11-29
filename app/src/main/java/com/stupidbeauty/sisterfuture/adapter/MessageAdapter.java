package com.stupidbeauty.sisterfuture.adapter;

import com.stupidbeauty.sisterfuture.bean.Attachment;
import com.stupidbeauty.sisterfuture.bean.MessageItem;
import com.stupidbeauty.sisterfuture.bean.MessageType;
import com.stupidbeauty.sisterfuture.bean.ModelUsage;
import androidx.recyclerview.widget.RecyclerView;
import android.text.Spannable;
import android.text.Selection;
import butterknife.ButterKnife;
import com.stupidbeauty.sisterfuture.R;
import java.util.List;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import android.view.LayoutInflater;
import android.widget.ImageView;
import java.util.ArrayList;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.ActionMode;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.PopupMenu;
import androidx.recyclerview.widget.RecyclerView;
import butterknife.BindView;
import io.noties.markwon.Markwon;
import io.noties.markwon.core.CorePlugin;
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin;
import io.noties.markwon.ext.tables.TablePlugin;
import com.stupidbeauty.sisterfuture.utils.FileLogger;
import com.stupidbeauty.sisterfuture.utils.MarkdownRenderDiagnostics;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import org.json.JSONArray;
import org.json.JSONObject;
import com.stupidbeauty.sisterfuture.ContextManager;

public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final com.stupidbeauty.sisterfuture.utils.PerformanceStats MARKDOWN_PERF = new com.stupidbeauty.sisterfuture.utils.PerformanceStats();
    private static final int TYPE_USER = 0;
    private static final int TYPE_AI = 1;
    private static final int TYPE_TOOL_CALL_RESULT = 2;
    
    // 🔥 #4881 救援模式：仅限制 TOOL_CALL_RESULT 类型消息的最大显示长度
    private static final int MAX_TOOL_RESULT_DISPLAY_LENGTH = 10000; // 10KB 显示限制
    private static final long MAX_LOCAL_ATTACHMENT_IMAGE_BYTES = 32L * 1024 * 1024;
    private static final int MAX_LOCAL_ATTACHMENT_BITMAP_DIMENSION = 2048;
    private static final String TAG = "MessageAdapter";

    // 🔍 任务 #958696185511 子任务 #958698646241（2/4 方案A）：
    // 流式输出防抖刷新，减少 Markdown 重复重建次数。
    private static final long STREAMING_DEBOUNCE_MS = 300;
    private final Handler streamingHandler = new Handler(Looper.getMainLooper());
    private Runnable pendingStreamingUpdate;
    private int streamingPosition = -1;

    private List<MessageItem> messages = new ArrayList<>();
    
    // 🗑️ 删除消息回调接口 - 传递 messageId 以便精确删除
    public interface OnMessageDeleteListener {
        void onMessageDeleted(MessageItem message, int position, String messageId);
    }
    
    private OnMessageDeleteListener deleteListener;
    
    public void setOnMessageDeleteListener(OnMessageDeleteListener listener) {
        this.deleteListener = listener;
    }

    // 🆕 添加 ContextManager 引用，用于数据源驱动架构
    private ContextManager contextManager;
    
    public void setContextManager(ContextManager contextManager) {
        this.contextManager = contextManager;
    }

    // 🆕 从数据源刷新 Adapter
    public void refreshFromDataSource() {
        if (contextManager != null) {
            List<JSONObject> history = contextManager.getHistory();
            messages.clear();
            
            for (int i = 0; i < history.size(); i++) {
                JSONObject msg = history.get(i);
                String role = msg.optString("role");
                Object contentObj = msg.opt("content");
                String toolCallId = msg.optString("tool_call_id");
                String messageId = msg.optString("id"); // 🆕 从数据源读取 messageId
                JSONArray toolCalls = msg.optJSONArray("tool_calls");

                if ("tool".equals(role) && !toolCallId.isEmpty()) {
                    String toolName = msg.optString("name", "unknown_tool");
                    String content = msg.optString("content");
                    String displayText = "🛠️ 工具调用结果：" + toolName + "\n" + content;
                    MessageItem item = new MessageItem(displayText, MessageType.TOOL_CALL_RESULT);
                    try {
                        JSONObject result = new JSONObject(content);
                        item.setAttachments(Attachment.fromJsonArray(result.optJSONArray("attachments")));
                    } catch (Exception ignored) {
                    }
                    // 🆕 设置 messageId
                    if (messageId != null && !messageId.isEmpty()) {
                        item.setMessageId(messageId);
                    }
                    messages.add(item);
                }
                else if ("user".equals(role)) {
                    if (contentObj instanceof JSONArray) {
                        JSONArray contentArray = (JSONArray) contentObj;
                        StringBuilder textBuilder = new StringBuilder();
                        String imageUrl = null;
                        boolean imageUrlIsRemote = false; // 🔥 新增（任务 #910050720382）：标记 imageUrl 是否为远程 URL
                        
                        for (int j = 0; j < contentArray.length(); j++) {
                            try {
                                JSONObject item = contentArray.optJSONObject(j);
                                if (item == null) continue;
                                
                                String type = item.optString("type");
                                if ("text".equals(type)) {
                                    textBuilder.append(item.optString("text"));
                                }
                                else if ("image_url".equals(type)) {
                                    JSONObject imageUrlObj = item.optJSONObject("image_url");
                                    if (imageUrlObj != null) {
                                        String url = imageUrlObj.optString("url");
                                        if (url != null) {
                                            // 🔥 双格式识别（任务 #910050720382）
                                            if (url.startsWith("https://") || url.startsWith("http://")) {
                                                imageUrl = url;
                                                imageUrlIsRemote = true;
                                            }
                                            else if (url.startsWith("data:image/jpeg;base64,")) {
                                                int commaIndex = url.lastIndexOf(',');
                                                if (commaIndex > 0) {
                                                    imageUrl = url.substring(commaIndex + 1);
                                                } else {
                                                    imageUrl = url;
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            catch (Exception e) {
                                FileLogger.e(TAG, "解析多模态消息失败", e);
                            }
                        }
                        
                        MessageItem item = new MessageItem(textBuilder.toString(), MessageType.USER, imageUrl);
                        // 🔥 新增（任务 #910050720382）：标记 imageUrl 是否为远程 URL
                        if (imageUrlIsRemote) {
                            item.setImageUrlRemote(true);
                        }
                        item.setAttachments(Attachment.fromJsonArray(msg.optJSONArray("local_attachments")));
                        // 🆕 设置 messageId
                        if (messageId != null && !messageId.isEmpty()) {
                            item.setMessageId(messageId);
                        }
                        messages.add(item);
                    }
                    else {
                        String content = msg.optString("content");
                        if (!content.isEmpty()) {
                            MessageItem item = new MessageItem(content, MessageType.USER);
                            // 🆕 设置 messageId
                            if (messageId != null && !messageId.isEmpty()) {
                                item.setMessageId(messageId);
                            }
                            messages.add(item);
                        }
                    }
                }
                else if ("assistant".equals(role)) {
                    if (toolCalls != null && toolCalls.length() > 0) {
                        String assistantContent = msg.optString("content", "");
                        StringBuilder callText = new StringBuilder();
                        if (!assistantContent.trim().isEmpty()) {
                            callText.append(assistantContent).append("\n\n");
                        }
                        callText.append("🛠️ 正在调用工具：\n");
                        for (int j = 0; j < toolCalls.length(); j++) {
                            try {
                                JSONObject toolCall = toolCalls.getJSONObject(j);
                                JSONObject func = toolCall.optJSONObject("function");
                                if (func != null) {
                                    String toolName = func.optString("name", "unknown");
                                    callText.append("- `").append(toolName).append("`").append("\n");
                                }
                            }
                            catch (Exception e) {
                                FileLogger.e(TAG, "解析工具调用失败", e);
                            }
                        }
                        MessageItem item = new MessageItem(callText.toString(), MessageType.AI);
                        // 🆕 设置 messageId
                        if (messageId != null && !messageId.isEmpty()) {
                            item.setMessageId(messageId);
                        }
                        messages.add(item);
                    }
                    else if (!msg.optString("content").isEmpty()) {
                        MessageItem item = new MessageItem(msg.optString("content"), MessageType.AI);
                        item.setModelUsage(ModelUsage.fromJson(
                            msg.optJSONObject(ModelUsage.LOCAL_METADATA_KEY)));
                        // 🆕 设置 messageId
                        if (messageId != null && !messageId.isEmpty()) {
                            item.setMessageId(messageId);
                        }
                        messages.add(item);
                    }
                }
            }
            
            notifyDataSetChanged();
            FileLogger.i(TAG, "✅ [REFRESH] 已从数据源刷新消息列表，共 " + messages.size() + " 条");
        }
    }

    public MessageItem getItem(int position) {
        return messages.get(position);
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_USER) {
            View itemView = inflater.inflate(R.layout.item_user_message, parent, false);
            return new UserMessageViewHolder(itemView, messages, deleteListener);
        } else if (viewType == TYPE_AI) {
            View itemView = inflater.inflate(R.layout.item_ai_message, parent, false);
            return new AIMessageViewHolder(itemView, messages, deleteListener);
        } else {
            View itemView = inflater.inflate(R.layout.item_tool_call_result_message, parent, false);
            return new ToolCallResultViewHolder(itemView, messages, deleteListener);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        MessageItem message = messages.get(position);
        if (holder instanceof UserMessageViewHolder) {
            ((UserMessageViewHolder) holder).bind(message);
        } else if (holder instanceof AIMessageViewHolder) {
            ((AIMessageViewHolder) holder).bind(message);
        } else if (holder instanceof ToolCallResultViewHolder) {
            ((ToolCallResultViewHolder) holder).bind(message);
        }
    }

    @Override
    public int getItemViewType(int position) {
        MessageType type = messages.get(position).getType();
        switch (type) {
            case USER: return TYPE_USER;
            case AI: return TYPE_AI;
            case TOOL_CALL_RESULT: return TYPE_TOOL_CALL_RESULT;
            default: throw new IllegalArgumentException("Unknown message type");
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    @Override
    public void onViewRecycled(@NonNull RecyclerView.ViewHolder holder) {
        if (holder instanceof UserMessageViewHolder) {
            ((UserMessageViewHolder) holder).releaseVideos();
        } else if (holder instanceof ToolCallResultViewHolder) {
            ((ToolCallResultViewHolder) holder).releaseVideos();
        }
        super.onViewRecycled(holder);
    }

    // 🔗 新增：添加消息并返回消息项，方便后续关联
    public MessageItem addMessage(MessageItem message) {
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
        return message;
    }

    // 🔗 新增：根据消息 ID 查找位置
    public int getMessagePositionById(String messageId) {
        if (messageId == null || messageId.isEmpty()) {
            return -1;
        }
        
        for (int i = 0; i < messages.size(); i++) {
            MessageItem item = messages.get(i);
            if (item.getMessageId() != null && item.getMessageId().equals(messageId)) {
                return i;
            }
        }
        return -1;
    }

    // 🔗 新增：根据消息 ID 移除消息条目
    // 🆕 #821166321034 修复 RecyclerView IndexOutOfBoundsException 崩溃
    // 原因：notifyItemRemoved + notifyItemRangeChanged 在异步预取时导致 GapWorker 访问过时 position
    // 最小化修改：只改删除方法，其他代码保持原样
    public boolean removeMessageById(String messageId) {
        int position = getMessagePositionById(messageId);
        if (position >= 0) {
            MessageItem removed = messages.remove(position);
            notifyDataSetChanged(); // 改用 notifyDataSetChanged 避免 GapWorker 崩溃
            
            // 回调删除监听器，传递 messageId
            if (deleteListener != null) {
                deleteListener.onMessageDeleted(removed, position, messageId);
            }
            return true;
        }
        return false;
    }
    
    // 🗑️ 根据位置移除消息
    // 🆕 #821166321034 修复 RecyclerView IndexOutOfBoundsException 崩溃
    public boolean removeMessage(int position) {
        if (position >= 0 && position < messages.size()) {
            MessageItem removed = messages.remove(position);
            notifyDataSetChanged(); // 改用 notifyDataSetChanged 避免 GapWorker 崩溃
            
            // 回调删除监听器，传递 messageId
            if (deleteListener != null) {
                String messageId = removed.getMessageId();
                deleteListener.onMessageDeleted(removed, position, messageId);
            }
            return true;
        }
        return false;
    }

    public void updateAiMessage(int position, String newText) {
        // 🆕 #821166321034 修复 ArrayIndexOutOfBoundsException 崩溃（length=N; index=-1）
        // 原因：SisterFutureActivity 在流式响应处理时会传入 lastPosition = getItemCount() - 1，
        //       当消息列表为空（刚清空上下文 / 初始化阶段）时，position = -1，
        //       直接 messages.get(-1) 会抛 ArrayIndexOutOfBoundsException 崩溃。
        // 最小化修改：仅在这里加边界判断，其他代码保持原样。
        if (position < 0 || position >= messages.size()) {
            FileLogger.w(TAG, "⚠️ [UPDATE_AI_SKIP] updateAiMessage 跳过越界 position=" + position + " | size=" + messages.size());
            return;
        }
        MessageItem item = messages.get(position);
        if (item.getType() == MessageType.AI) {
            item.text = newText;
            // 🔍 任务 #958696185511 子任务 #958698646241（2/4 方案A）：
            // 流式输出防抖刷新，减少 Markdown 重复重建次数。
            scheduleStreamingUpdate(position);
        }
    }

    // 🔍 任务 #958696185511 子任务 #958698646241（2/4 方案A）：
    // 防抖刷新：延迟 STREAMING_DEBOUNCE_MS 后再 notifyItemChanged。
    // 如果期间又有新的更新，重新计时。
    private void scheduleStreamingUpdate(int position) {
        streamingPosition = position;
        if (pendingStreamingUpdate != null) {
            streamingHandler.removeCallbacks(pendingStreamingUpdate);
        }
        pendingStreamingUpdate = () -> {
            if (streamingPosition >= 0 && streamingPosition < messages.size()) {
                notifyItemChanged(streamingPosition);
            }
            pendingStreamingUpdate = null;
        };
        streamingHandler.postDelayed(pendingStreamingUpdate, STREAMING_DEBOUNCE_MS);
    }

    // 🔍 任务 #958696185511 子任务 #958698646241（2/4 方案A）：
    // 流式结束时立即刷新，确保最终内容完整显示。
    public void flushStreamingUpdate() {
        if (pendingStreamingUpdate != null) {
            streamingHandler.removeCallbacks(pendingStreamingUpdate);
            pendingStreamingUpdate.run();
            pendingStreamingUpdate = null;
            streamingPosition = -1;
            FileLogger.d(TAG, "🔍 [STREAMING_FLUSH] 流式防抖已刷新");
        }
    }


    public void updateAiMessageById(String messageId, String newText) {
        int position = getMessagePositionById(messageId);
        if (position < 0) {
            FileLogger.w(TAG, "⚠️ [UPDATE_AI_SKIP] 未找到消息 ID=" + messageId);
            return;
        }
        updateAiMessage(position, newText);
    }

    public void updateAiUsageByMessageId(String messageId, ModelUsage modelUsage) {
        int position = getMessagePositionById(messageId);
        if (position < 0) {
            FileLogger.w(TAG, "⚠️ [UPDATE_USAGE_SKIP] 未找到消息 ID=" + messageId);
            return;
        }

        MessageItem item = messages.get(position);
        if (item.getType() == MessageType.AI) {
            item.setModelUsage(modelUsage);
            notifyItemChanged(position);
        }
    }

    // 🔥 #4881 救援：仅截断工具调用结果消息的超长文本
    private static String limitToolResultDisplayLength(String text) {
        if (text == null) {
            return "";
        }
        if (text.length() > MAX_TOOL_RESULT_DISPLAY_LENGTH) {
            FileLogger.w(TAG, "🔥 工具结果文本超长，截断显示：" + text.length() + " → " + MAX_TOOL_RESULT_DISPLAY_LENGTH + " 字符");
            return text.substring(0, MAX_TOOL_RESULT_DISPLAY_LENGTH) + "\n\n... [内容过长，已截断显示 " + (text.length() - MAX_TOOL_RESULT_DISPLAY_LENGTH) + " 字符] ...";
        }
        return text;
    }

    private static boolean addVideoView(android.view.ViewGroup videoContainer, String url,
                                        android.content.Context ctx, int currentCount) {
        try {
            if (videoContainer == null) return false;
            java.io.File videoFile = resolveLocalAttachmentFile(url);
            if (videoFile == null) return false;
            String localPath = videoFile.getAbsolutePath();
            if (!videoFile.exists()) {
                FileLogger.e(TAG, "❌ [VIDEO_FILE_MISSING] 视频文件不存在: " + localPath);
                return false;
            }

            FullWidthVideoView videoView = new FullWidthVideoView(ctx);
            android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
            if (currentCount > 0) lp.topMargin = (int)(8 * ctx.getResources().getDisplayMetrics().density);
            videoView.setLayoutParams(lp);
            videoView.setOnPreparedListener(player -> {
                videoView.setVideoSize(player.getVideoWidth(), player.getVideoHeight());
                videoView.seekTo(100);
            });
            videoView.setVideoURI(android.net.Uri.fromFile(videoFile));
            videoView.setMediaController(new android.widget.MediaController(ctx));
            videoContainer.addView(videoView);
            return true;
        } catch (Exception e) {
            FileLogger.e(TAG, "❌ [ADD_VIDEO_VIEW_ERROR] 添加视频视图失败", e);
            return false;
        }
    }

    private static java.io.File resolveLocalAttachmentFile(String url) {
        if (url == null || !url.startsWith("file://")) return null;
        String rawPath = url.substring("file://".length());
        if (rawPath.isEmpty()) return null;

        // 工具附件历史上同时存在原始路径和 Uri.fromFile 编码路径。
        java.io.File rawFile = new java.io.File(rawPath);
        if (!rawFile.isAbsolute()) return null;
        if (rawFile.exists()) return rawFile;
        if (rawPath.indexOf('#') >= 0 || rawPath.indexOf('?') >= 0) return rawFile;
        String decodedPath = android.net.Uri.parse(url).getPath();
        if (decodedPath == null) return rawFile;
        java.io.File decodedFile = new java.io.File(decodedPath);
        return decodedFile.isAbsolute() ? decodedFile : null;
    }

    private static Bitmap decodeLocalAttachmentBitmap(String localPath) {
        try {
            java.io.File imageFile = new java.io.File(localPath);
            if (!imageFile.isFile() || imageFile.length() > MAX_LOCAL_ATTACHMENT_IMAGE_BYTES) {
                return null;
            }

            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(localPath, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

            int sampleSize = 1;
            while ((bounds.outWidth / sampleSize > MAX_LOCAL_ATTACHMENT_BITMAP_DIMENSION
                    || bounds.outHeight / sampleSize > MAX_LOCAL_ATTACHMENT_BITMAP_DIMENSION)
                    && sampleSize <= Integer.MAX_VALUE / 2) {
                sampleSize *= 2;
            }

            BitmapFactory.Options decodeOptions = new BitmapFactory.Options();
            decodeOptions.inSampleSize = sampleSize;
            return BitmapFactory.decodeFile(localPath, decodeOptions);
        } catch (OutOfMemoryError error) {
            FileLogger.e(TAG, "本地附件图片内存不足，已跳过显示");
            return null;
        }
    }

    /** Keeps videos full-width and derives height from the video's own aspect ratio. */
    private static class FullWidthVideoView extends android.widget.VideoView {
        private int videoWidth;
        private int videoHeight;
        private final int initialHeight;

        FullWidthVideoView(Context context) {
            super(context);
            initialHeight = Math.round(220 * context.getResources().getDisplayMetrics().density);
        }

        void setVideoSize(int width, int height) {
            if (width > 0 && height > 0) {
                videoWidth = width;
                videoHeight = height;
                requestLayout();
            }
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int width = View.MeasureSpec.getSize(widthMeasureSpec);
            if (videoWidth > 0 && videoHeight > 0 && width > 0) {
                int height = Math.round((float) width * videoHeight / videoWidth);
                setMeasuredDimension(width, height);
            } else {
                setMeasuredDimension(width, initialHeight);
            }
        }
    }

    private static void clearVideoViews(android.view.ViewGroup container) {
        if (container == null) return;
        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            if (child instanceof android.widget.VideoView) {
                ((android.widget.VideoView) child).stopPlayback();
            }
        }
        container.removeAllViews();
    }
    
    // 🗑️ 显示长按菜单（同时包含"删除"和"复制"选项）- 传递 messageId
    private static void showLongPressMenuStatic(View anchorView, MessageItem message, int position, TextView textView, List<MessageItem> messagesList, OnMessageDeleteListener listener) {
        PopupMenu popup = new PopupMenu(anchorView.getContext(), anchorView);
        popup.getMenu().add(0, 1, 0, "删除");
        popup.getMenu().add(0, 2, 1, "复制");
        
        // 获取 messageId
        String messageId = message.getMessageId();
        
        popup.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) {
                // 删除消息 - 传递 messageId 以便精确删除
                if (position >= 0 && position < messagesList.size()) {
                    MessageItem removed = messagesList.remove(position);
                    // 回调删除监听器，传递 messageId
                    if (listener != null) {
                        listener.onMessageDeleted(removed, position, messageId);
                    }
                }
                return true;
            } else if (item.getItemId() == 2) {
                // 复制文本
                String selectedText = textView.getText().toString();
                ClipboardManager clipboard = (ClipboardManager)anchorView.getContext().getSystemService(Context.CLIPBOARD_SERVICE);
                android.content.ClipData clip = android.content.ClipData.newPlainText("selected text", selectedText);
                clipboard.setPrimaryClip(clip);
                return true;
            }
            return false;
        });
        popup.show();
    }

    public static class UserMessageViewHolder extends RecyclerView.ViewHolder 
    {
      @BindView(R.id.user_text) TextView textView;
      @BindView(R.id.user_image) ImageView imageView;
      @BindView(R.id.user_videos_container) android.view.ViewGroup videoContainer;
      private List<MessageItem> messagesRef;
      private MessageAdapter.OnMessageDeleteListener deleteListenerRef;

      public UserMessageViewHolder(View itemView, List<MessageItem> messages, MessageAdapter.OnMessageDeleteListener deleteListener) 
      {
        super(itemView);
        ButterKnife.bind(this, itemView);
        this.messagesRef = messages;
        this.deleteListenerRef = deleteListener;
        
        // 🗑️ 长按显示菜单
        itemView.setOnLongClickListener(v -> {
            int position = getBindingAdapterPosition();
            if (position != RecyclerView.NO_POSITION && messagesRef != null)
                showLongPressMenuStatic(v, messagesRef.get(position), position, textView, messagesRef, deleteListenerRef);
            return true;
        });
        
        // 保留原有文本选择功能
        textView.setCustomSelectionActionModeCallback(new ActionMode.Callback() 
        {
          @Override
          public boolean onCreateActionMode(ActionMode mode, Menu menu) 
          {
            return true;
          }

          @Override
          public boolean onPrepareActionMode(ActionMode mode, Menu menu) 
          {
            return false;
          }

          @Override
          public boolean onActionItemClicked(ActionMode mode, MenuItem item) 
          {
            if (item.getItemId() == android.R.id.copy) 
            {
              String selectedText = textView.getText().toString();
              ClipboardManager clipboard = (ClipboardManager)itemView.getContext().getSystemService(Context.CLIPBOARD_SERVICE);
              android.content.ClipData clip = android.content.ClipData.newPlainText("selected text", selectedText);
              clipboard.setPrimaryClip(clip);
              mode.finish();
              return true;
            }
            return false;
          }

          @Override
          public void onDestroyActionMode(ActionMode mode) 
          {
            Spannable spannable = (Spannable)textView.getText();
            Selection.setSelection(spannable, 0, 0);
          }
        });
      }

      public void bind(MessageItem message) 
      {
        clearVideoViews(videoContainer);
        int videoCount = 0;
        if (message.getAttachments() != null) {
          for (Attachment attachment : message.getAttachments()) {
            if (attachment != null && "video".equals(attachment.getType())
                && addVideoView(videoContainer, attachment.getUrl(), itemView.getContext(), videoCount)) {
              videoCount++;
            }
          }
        }
        videoContainer.setVisibility(videoCount > 0 ? View.VISIBLE : View.GONE);

        // 🖼️ 检测是否有图片
        if (message.getImageUrl() != null && !message.getImageUrl().isEmpty()) 
        {
          // 🔥 新增（任务 #910050720382）：远程 https URL 分支
          if (message.isImageUrlRemote()) 
          {
            final String remoteUrl = message.getImageUrl();
            final android.widget.ImageView targetImageView = imageView;
            new Thread(() -> {
              try {
                java.net.URL imageUrlObj = new java.net.URL(remoteUrl);
                java.net.HttpURLConnection conn = (java.net.HttpURLConnection) imageUrlObj.openConnection();
                conn.setConnectTimeout(10 * 1000);
                conn.setReadTimeout(30 * 1000);
                conn.setDoInput(true);
                conn.connect();
                java.io.InputStream is = conn.getInputStream();
                final android.graphics.Bitmap bitmap = android.graphics.BitmapFactory.decodeStream(is);
                is.close();
                conn.disconnect();
                if (bitmap != null) {
                  targetImageView.post(() -> {
                    targetImageView.setImageBitmap(bitmap);
                    targetImageView.setVisibility(View.VISIBLE);
                  });
                }
              } catch (Exception e) {
                FileLogger.e(TAG, "❌ [REMOTE_IMAGE_LOAD_ERROR] 加载远程图片失败 | url=" + remoteUrl, e);
              }
            }, "RemoteImageLoader").start();
            textView.setText(message.getText());
            return;
          }
          
          FileLogger.d(TAG, "🖼️ [IMAGE_FOUND] 检测到图片，开始解码");
          try 
          {
            // 处理 Base64 前缀 - 支持多种格式
            String base64Data = message.getImageUrl();
            
            // 检查并去除 data:image/...;base64, 前缀
            if (base64Data.startsWith("data:image")) 
            {
              int commaIndex = base64Data.indexOf(',');
              if (commaIndex > 0) 
              {
                String prefix = base64Data.substring(0, commaIndex);
                base64Data = base64Data.substring(commaIndex + 1);
                FileLogger.d(TAG, "✂️ [PREFIX_REMOVED] 已去除 Base64 前缀：" + prefix);
              }
            }
            
            // 清理可能存在的空白字符
            base64Data = base64Data.trim();
            
            // 验证 Base64 字符串是否有效
            if (base64Data.isEmpty()) 
            {
              FileLogger.e(TAG, "❌ [BASE64_EMPTY] Base64 数据为空");
              imageView.setImageBitmap(null);
              imageView.setVisibility(View.GONE);
              return;
            }
            
            FileLogger.d(TAG, "📦 [DECODE_START] 开始 Base64 解码 | 数据长度=" + base64Data.length());
            
            // 解码 Base64 图片 - 使用 NO_WRAP 标志
            byte[] decodedString = Base64.decode(base64Data, Base64.NO_WRAP);
            FileLogger.d(TAG, "✅ [DECODED] Base64 解码完成 | 字节数组长度=" + decodedString.length);
            
            Bitmap decodedBitmap = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
            
            if (decodedBitmap != null) 
            {
              FileLogger.d(TAG, "✅ [BITMAP_DECODED] 图片解码成功，尺寸：" + decodedBitmap.getWidth() + "x" + decodedBitmap.getHeight());
              // 显示图片
              imageView.setImageBitmap(decodedBitmap);
              imageView.setVisibility(View.VISIBLE);
            }
            else 
            {
              FileLogger.e(TAG, "❌ [BITMAP_NULL] BitmapFactory.decodeByteArray 返回 null");
              imageView.setImageBitmap(null);
              imageView.setVisibility(View.GONE);
            }
            
            // 文字部分只显示非图片内容（如果有）
            textView.setText(message.getText());
            FileLogger.d(TAG, "📝 [TEXT_SET] 文字已设置，长度：" + (message.getText() != null ? message.getText().length() : 0));
          }
          catch (IllegalArgumentException e) 
          {
            FileLogger.e(TAG, "❌ [DECODE_ERROR] Base64 格式错误", e);
            FileLogger.e(TAG, "   📋 [RAW_DATA] Base64 前 100 字符：" + (message.getImageUrl().length() > 100 ? message.getImageUrl().substring(0, 100) + "..." : message.getImageUrl()));
            imageView.setImageBitmap(null);
            imageView.setVisibility(View.GONE);
            textView.setText(message.getText());
          }
          catch (Exception e) 
          {
            FileLogger.e(TAG, "❌ [DECODE_ERROR] 图片解码失败", e);
            imageView.setImageBitmap(null);
            imageView.setVisibility(View.GONE);
            textView.setText(message.getText());
          }
        }
        else 
        {
          // 没有图片，隐藏 ImageView，只显示文字
          imageView.setImageBitmap(null); // 清除旧图片，防止复用
          imageView.setVisibility(View.GONE);
          textView.setText(message.getText());
        }
      }

      public void releaseVideos() {
        clearVideoViews(videoContainer);
      }
    }

    public static class AIMessageViewHolder extends RecyclerView.ViewHolder {
        @BindView(R.id.ai_text) TextView textView;
        @BindView(R.id.ai_usage) TextView usageView;

        private final Markwon markwon;
        private List<MessageItem> messagesRef;
        private MessageAdapter.OnMessageDeleteListener deleteListenerRef;

        public AIMessageViewHolder(View itemView, List<MessageItem> messages, MessageAdapter.OnMessageDeleteListener deleteListener) {
            super(itemView);
            ButterKnife.bind(this, itemView);
            this.messagesRef = messages;
            this.deleteListenerRef = deleteListener;
            
            markwon = Markwon.builder(itemView.getContext())
                .usePlugin(CorePlugin.create())
                .usePlugin(StrikethroughPlugin.create())
                .usePlugin(TablePlugin.create(itemView.getContext()))
                .build();
            
            // 🗑️ 长按显示菜单
            itemView.setOnLongClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION && messagesRef != null)
                    showLongPressMenuStatic(v, messagesRef.get(position), position, textView, messagesRef, deleteListenerRef);
                return true;
            });
            
            // 保留原有文本选择功能
            textView.setCustomSelectionActionModeCallback(new ActionMode.Callback() {
                @Override
                public boolean onCreateActionMode(ActionMode mode, Menu menu) {
                    return true;
                }

                @Override
                public boolean onPrepareActionMode(ActionMode mode, Menu menu) {
                    return false;
                }

                @Override
                public boolean onActionItemClicked(ActionMode mode, MenuItem item) {
                    if (item.getItemId() == android.R.id.copy) {
                        String selectedText = textView.getText().toString();
                        ClipboardManager clipboard = (ClipboardManager)itemView.getContext().getSystemService(Context.CLIPBOARD_SERVICE);
                        android.content.ClipData clip = android.content.ClipData.newPlainText("selected text", selectedText);
                        clipboard.setPrimaryClip(clip);
                        mode.finish();
                        return true;
                    }
                    return false;
                }

                @Override
                public void onDestroyActionMode(ActionMode mode) {
                    Spannable spannable = (Spannable)textView.getText();
                    Selection.setSelection(spannable, 0, 0);
                }
            });
        }

        public void bind(MessageItem message) {
            long started = System.nanoTime();
            try {
                markwon.setMarkdown(textView, message.getText());
            } finally {
                long elapsed = System.nanoTime() - started;
                MARKDOWN_PERF.record(elapsed);
                MARKDOWN_PERF.report("message_markdown_bind", false);
                // 🔍 任务 #958696185511 子任务 #958698459506（1/4 测量）：
                // 观测流式期间的 Markdown 渲染次数、表格形态切换与高度变化。
                // 纯观测，不改变任何渲染行为；不在流式会话中时该调用为空操作。
                MarkdownRenderDiagnostics.recordBind(message.getText(), elapsed, textView.getHeight());
                // 🔍 加日志确认表格切换时机
                boolean hasTable = message.getText() != null && message.getText().contains("|---|");
                FileLogger.d(TAG, "🔍 [BIND_DIAG] position=" + getBindingAdapterPosition() + " hasTable=" + hasTable + " textLen=" + (message.getText() != null ? message.getText().length() : 0));
            }
            ModelUsage usage = message.getModelUsage();
            if (usage != null && usage.hasAnyUsage()) {
                usageView.setText(usage.buildCompactSummary());
                usageView.setVisibility(View.VISIBLE);
            } else {
                usageView.setText("");
                usageView.setVisibility(View.GONE);
            }
        }
    }

    public static class ToolCallResultViewHolder extends RecyclerView.ViewHolder {
        @BindView(R.id.tool_call_result_text) TextView textView;
        private boolean isExpanded = false;
        private boolean suppressNextExpandToggle = false;
        private List<MessageItem> messagesRef;
        private MessageAdapter.OnMessageDeleteListener deleteListenerRef;

        public ToolCallResultViewHolder(View itemView, List<MessageItem> messages, MessageAdapter.OnMessageDeleteListener deleteListener) {
            super(itemView);
            ButterKnife.bind(this, itemView);
            this.messagesRef = messages;
            this.deleteListenerRef = deleteListener;
            
            // 🗑️ 长按显示菜单
            itemView.setOnLongClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION && messagesRef != null)
                    showLongPressMenuStatic(v, messagesRef.get(position), position, textView, messagesRef, deleteListenerRef);
                return true;
            });
            
            // 视频播放器及 MediaController 都位于消息根视图内部。记录触摸是否发生在
            // 视频区域，避免播放器交互同时触发工具消息文字的展开/收起。
            itemView.setOnTouchListener((v, event) -> {
                if (event.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) {
                    View videoContainer = itemView.findViewById(R.id.tool_call_result_videos_container);
                    suppressNextExpandToggle = isTouchInsideView(event, videoContainer);
                }
                return false;
            });

            // 点击非视频区域时切换展开/收起状态
            itemView.setOnClickListener(v -> {
                if (suppressNextExpandToggle) {
                    suppressNextExpandToggle = false;
                    return;
                }
                isExpanded = !isExpanded;
                if (isExpanded) {
                    textView.setMaxLines(Integer.MAX_VALUE);
                    textView.setEllipsize(null);
                } else {
                    textView.setMaxLines(5);
                    textView.setEllipsize(android.text.TextUtils.TruncateAt.END);
                }
            });
            
            // 保留原有文本选择功能
            textView.setCustomSelectionActionModeCallback(new ActionMode.Callback() {
                @Override
                public boolean onCreateActionMode(ActionMode mode, Menu menu) {
                    return true;
                }

                @Override
                public boolean onPrepareActionMode(ActionMode mode, Menu menu) {
                    return false;
                }

                @Override
                public boolean onActionItemClicked(ActionMode mode, MenuItem item) {
                    if (item.getItemId() == android.R.id.copy) {
                        String selectedText = textView.getText().toString();
                        ClipboardManager clipboard = (ClipboardManager)itemView.getContext().getSystemService(Context.CLIPBOARD_SERVICE);
                        android.content.ClipData clip = android.content.ClipData.newPlainText("selected text", selectedText);
                        clipboard.setPrimaryClip(clip);
                        mode.finish();
                        return true;
                    }
                    return false;
                }

                @Override
                public void onDestroyActionMode(ActionMode mode) {
                    Spannable spannable = (Spannable)textView.getText();
                    Selection.setSelection(spannable, 0, 0);
                }
            });
        }

        private static boolean isTouchInsideView(android.view.MotionEvent event, View target) {
            if (target == null || target.getVisibility() != View.VISIBLE) {
                return false;
            }
            android.graphics.Rect visibleBounds = new android.graphics.Rect();
            return target.getGlobalVisibleRect(visibleBounds)
                && visibleBounds.contains((int) event.getRawX(), (int) event.getRawY());
        }

        public void bind(MessageItem message) {
            // 🔥 #4881 仅工具调用结果消息限制显示长度
            String text = limitToolResultDisplayLength(message.getText());
            textView.setText(text);
            // 重置状态 - 依赖布局文件中的 maxLines 和 ellipsize 设置
            isExpanded = false;
            suppressNextExpandToggle = false;
            textView.setMaxLines(5);
            textView.setEllipsize(android.text.TextUtils.TruncateAt.END);
            // 🆕 渲染附件图片：遍历 message.getAttachments()，对 image 类型解码并显示
            renderAttachments(message);
        }

        // 🆕 渲染附件图片（多个 attachment 在 tool_call_result_images_container 容器中等宽显示，保持宽高比）
        // 🆕 支持三种 URL 格式：data:image/...;base64,xxx、纯 Base64、file:///绝对路径
        // 🆕 布局：图片宽度 = 容器宽度（MATCH_PARENT），高度按 bitmap 宽高比自动计算
        // 🆕 修复 #883422015337：新增 video 类型分支，渲染到 tool_call_result_videos_container
        private void renderAttachments(MessageItem message) {
            try {
                java.util.List<Attachment> attachments = message.getAttachments();
                android.view.ViewGroup imageContainer = itemView.findViewById(
                    com.stupidbeauty.sisterfuture.R.id.tool_call_result_images_container);
                android.view.ViewGroup videoContainer = itemView.findViewById(
                    com.stupidbeauty.sisterfuture.R.id.tool_call_result_videos_container);
                if (imageContainer == null) {
                    FileLogger.w(TAG, "⚠️ [IMAGE_CONTAINER_NULL] 找不到附件容器，跳过渲染");
                    return;
                }
                // 先清空旧内容（防止 RecyclerView 复用时显示错误图片）
                imageContainer.removeAllViews();
                if (videoContainer != null) {
                    clearVideoViews(videoContainer);
                }
                if (attachments == null || attachments.isEmpty()) {
                    imageContainer.setVisibility(android.view.View.GONE);
                    if (videoContainer != null) videoContainer.setVisibility(android.view.View.GONE);
                    FileLogger.d(TAG, "📦 [NO_ATTACHMENTS] 无附件，隐藏图片容器");
                    return;
                }
                android.content.Context ctx = itemView.getContext();
                int imageCount = 0;
                int videoCount = 0;
                for (int i = 0; i < attachments.size(); i++) {
                    Attachment att = attachments.get(i);
                    if (att == null) continue;
                    String type = att.getType();
                    String url = att.getUrl();
                    FileLogger.d(TAG, "📦 [ATTACHMENT_" + i + "] type=" + type + " | url=" + url);
                    // 🆕 修复 #883422015337：video 分支
                    if ("video".equals(type) && url != null && url.startsWith("file://")) {
                        if (MessageAdapter.addVideoView(videoContainer, url, ctx, videoCount)) {
                            videoCount++;
                        }
                        continue;
                    }
                    if (!"image".equals(type) || url == null || url.isEmpty()) {
                        continue;
                    }
                    // 去除可能的 data:image/...;base64, 前缀
                    String base64Data = url;
                    if (base64Data.startsWith("data:image")) {
                        int commaIndex = base64Data.indexOf(',');
                        if (commaIndex > 0) {
                            base64Data = base64Data.substring(commaIndex + 1);
                        }
                    }
                    Bitmap bitmap = null;
                    // 🆕 分支1：file:/// 本地路径（GenerateImageTool 实际产物）
                    if (base64Data.startsWith("file:///")) {
                        java.io.File localFile = MessageAdapter.resolveLocalAttachmentFile(base64Data);
                        if (localFile == null) continue;
                        String localPath = localFile.getAbsolutePath();
                        FileLogger.d(TAG, "📂 [FILE_PATH] 读取本地图片: " + localPath);
                        try {
                            bitmap = MessageAdapter.decodeLocalAttachmentBitmap(localPath);
                        } catch (Exception fileEx) {
                            FileLogger.w(TAG, "⚠️ [FILE_DECODE_FAIL] " + fileEx.getMessage());
                        }
                        if (bitmap == null) {
                            FileLogger.e(TAG, "❌ [FILE_BMP_NULL] 无法读取本地图片: " + localPath);
                            continue;
                        }
                        FileLogger.d(TAG, "✅ [FILE_DECODED] 本地图片尺寸: " + bitmap.getWidth() + "x" + bitmap.getHeight());
                    }
                    // 分支2：纯 Base64 数据
                    else {
                        try {
                            byte[] decodedBytes = Base64.decode(base64Data, Base64.NO_WRAP);
                            bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                        } catch (Exception e) {
                            FileLogger.e(TAG, "❌ [ATTACHMENT_DECODE_ERROR] 附件 #" + i + " 解码失败", e);
                            continue;
                        }
                        if (bitmap == null) {
                            FileLogger.e(TAG, "❌ [BITMAP_NULL] 解码失败，跳过附件 #" + i);
                            continue;
                        }
                        FileLogger.d(TAG, "✅ [IMAGE_DECODED] 附件 #" + i + " 尺寸: " + bitmap.getWidth() + "x" + bitmap.getHeight());
                    }
                    
                    // 🆕 等宽 + 保持宽高比布局
                    ImageView imageView = new ImageView(ctx);
                    
                    // 容器宽度（与上面文字消息等宽）
                    int containerWidth = imageContainer.getWidth();
                    if (containerWidth <= 0) {
                        // 容器还没 layout，用屏幕宽度估算
                        containerWidth = ctx.getResources().getDisplayMetrics().widthPixels 
                            - (int)(32 * ctx.getResources().getDisplayMetrics().density); // 减去外层 padding 16dp*2
                    }
                    
                    int bitmapWidth = bitmap.getWidth();
                    int bitmapHeight = bitmap.getHeight();
                    
                    // 按比例计算高度
                    int targetHeight = containerWidth * bitmapHeight / bitmapWidth;
                    
                    FileLogger.d(TAG, "📐 [IMAGE_LAYOUT] 原图 " + bitmapWidth + "x" + bitmapHeight 
                        + " → 渲染 " + containerWidth + "x" + targetHeight 
                        + " (宽高比 " + String.format("%.2f", (float)bitmapWidth / bitmapHeight) + ")");
                    
                    // MATCH_PARENT 宽度，wrap_content 高度（按比例）
                    android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        targetHeight);
                    if (imageCount > 0) {
                        lp.topMargin = (int)(8 * ctx.getResources().getDisplayMetrics().density);
                    }
                    imageView.setLayoutParams(lp);
                    // FIT_CENTER 保持比例完整显示，不裁剪
                    imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
                    imageView.setImageBitmap(bitmap);
                    imageView.setAdjustViewBounds(false);
                    imageContainer.addView(imageView);
                    imageCount++;
                }
                if (imageCount > 0) {
                    imageContainer.setVisibility(android.view.View.VISIBLE);
                    FileLogger.i(TAG, "🖼️ [ATTACHMENTS_RENDERED] 成功渲染 " + imageCount + " 张图片（等宽+保持比例）");
                } else {
                    imageContainer.setVisibility(android.view.View.GONE);
                }
                // 🆕 修复 #883422015337：显示/隐藏视频容器
                if (videoContainer != null) {
                    if (videoCount > 0) {
                        videoContainer.setVisibility(android.view.View.VISIBLE);
                        FileLogger.i(TAG, "🎬 [VIDEOS_RENDERED] 成功渲染 " + videoCount + " 个视频");
                    } else {
                        videoContainer.setVisibility(android.view.View.GONE);
                    }
                }
            } catch (Exception e) {
                FileLogger.e(TAG, "❌ [RENDER_ATTACHMENTS_ERROR] 渲染附件失败", e);
            }
        }

        public void releaseVideos() {
            View videoContainer = itemView.findViewById(R.id.tool_call_result_videos_container);
            if (videoContainer instanceof android.view.ViewGroup) {
                clearVideoViews((android.view.ViewGroup) videoContainer);
            }
        }

    }
}