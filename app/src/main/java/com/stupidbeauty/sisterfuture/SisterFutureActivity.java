// SisterFutureActivity.java
package com.stupidbeauty.sisterfuture;

import java.io.File;
import java.io.FileOutputStream;
import com.stupidbeauty.sisterfuture.tool.ToolRegistry;
import com.stupidbeauty.sisterfuture.tool.ToolManager;
import com.stupidbeauty.sisterfuture.manager.ModelAccessPointManager;
import com.stupidbeauty.sisterfuture.manager.MemoryManager;
import com.stupidbeauty.sisterfuture.ContextManager;
import com.stupidbeauty.sisterfuture.manager.SystemPromptManager;
import com.stupidbeauty.sisterfuture.utils.ContextLengthUtils;
import com.stupidbeauty.sisterfuture.utils.ToolResultLimiter;
import android.os.Handler;
import android.os.Looper;
import java.io.FileDescriptor;
import android.os.Build;
import com.stupidbeauty.sisterfuture.bean.MessageItem;
import com.stupidbeauty.sisterfuture.bean.MessageType;
import com.stupidbeauty.sisterfuture.bean.Attachment;
import com.stupidbeauty.sisterfuture.bean.AttachmentMetadata;
import com.stupidbeauty.sisterfuture.bean.ModelUsage;
import com.stupidbeauty.sisterfuture.bean.Delta;
import com.stupidbeauty.sisterfuture.bean.Choice;
import com.stupidbeauty.sisterfuture.bean.TongYiResponse;
import com.stupidbeauty.sisterfuture.tool.Tool;
import com.stupidbeauty.sisterfuture.bean.ToolCall;
import com.stupidbeauty.sisterfuture.bean.Function;
import com.stupidbeauty.sisterfuture.R;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import java.util.List;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.RadioGroup;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import androidx.activity.result.ActivityResultLauncher;
import android.net.Uri;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import android.util.Base64;
import androidx.activity.result.contract.ActivityResultContracts;
import java.io.FileInputStream;
import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.ActivityOptions;
import android.app.WallpaperManager;
import android.media.MediaScannerConnection;
import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Environment;
import android.os.LocaleList;
import android.os.PowerManager;
import android.os.Vibrator;
import android.speech.tts.TextToSpeech;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import com.stupidbeauty.builtinftp.BuiltinFtpServer;
import com.stupidbeauty.sisterfuture.listener.BuiltinFtpServerErrorListener;
import java.util.Timer;
import java.util.TimerTask;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.VolleyError;
import com.stupidbeauty.msclearnfootball.VoiceRecognizeResult;
import com.iflytek.cloud.ErrorCode;
import com.iflytek.cloud.RecognizerListener;
import com.iflytek.cloud.RecognizerResult;
import com.iflytek.cloud.SpeechConstant;
import com.iflytek.cloud.SpeechError;
import com.iflytek.cloud.SpeechUtility;
import com.stupidbeauty.sisterfuture.network.TongYiClient;
import com.stupidbeauty.sisterfuture.network.ModelAccessPoint;
import com.stupidbeauty.sisterfuture.network.TongYiClient.OnResponseListener;
import com.stupidbeauty.sisterfuture.adapter.MessageAdapter;
import com.stupidbeauty.sisterfuture.manager.GuideManager;
import com.stupidbeauty.sisterfuture.manager.PermissionManager;
import com.stupidbeauty.sisterfuture.manager.RepeatDetectionManager;
import com.stupidbeauty.sisterfuture.manager.OssManager;
import com.stupidbeauty.sisterfuture.manager.EmptyDeltaDetectionManager;
import com.stupidbeauty.sisterfuture.manager.TurnUsageTracker;
import com.stupidbeauty.sisterfuture.utils.FileLogger;
import com.stupidbeauty.sisterfuture.utils.MarkdownRenderDiagnostics;
import com.stupidbeauty.sisterfuture.utils.ToolArgumentsParser;
import com.google.gson.Gson;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.IOException;
import com.google.gson.JsonSyntaxException;
import com.stupidbeauty.sisterfuture.SisterFutureApplication;
import com.stupidbeauty.lanime.Constants;
import com.stupidbeauty.lanime.callback.CommitTextCallback;
import com.stupidbeauty.lanime.callback.PhoneInformationCallback;
import com.koushikdutta.async.http.server.AsyncHttpServer;
import com.koushikdutta.async.http.server.AsyncHttpServerRequest;
import com.koushikdutta.async.http.server.AsyncHttpServerResponse;
import com.koushikdutta.async.http.server.HttpServerRequestCallback;
import com.stupidbeauty.lanime.network.volley.MapUtils;
import com.stupidbeauty.sisterfuture.tool.Tool;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.LinearLayoutManager;
import android.util.Log;
import butterknife.OnClick;
import com.iflytek.cloud.SpeechRecognizer;
import butterknife.ButterKnife;
import butterknife.BindView;
import com.stupidbeauty.sisterfuture.bean.Delta;
import com.stupidbeauty.sisterfuture.bean.Choice;
import com.stupidbeauty.sisterfuture.bean.TongYiResponse;
import com.stupidbeauty.sisterfuture.bean.ToolCall;
import com.stupidbeauty.sisterfuture.bean.Function;
import net.tatans.tensorflowtts.utils.ThreadPoolManager;
import net.tatans.tensorflowtts.tts.TtsManager;

public class SisterFutureActivity extends Activity implements TextToSpeech.OnInitListener
{
  private GuideManager guideManager ;

  private JSONObject firstToolCallDelta = null;
  private boolean isFirstToolCallProcessed = false;
  private ModelAccessPointManager modelAccessPointManager;
  private ToolManager toolManager;
  private MemoryManager memoryManager;
  private RepeatDetectionManager repeatDetectionManager;

  private Map<Integer, String> indexToOriginalIdMap = new HashMap<>();
  private Map<String, Function> partialToolArgs = new HashMap<>();

  private static final Gson gson = new Gson();

  private SessionManager sessionManager;
  private long sessionGeneration;
  private final java.util.Map<Long, ContextManager> turnContexts = new java.util.concurrent.ConcurrentHashMap<>();
  private static final class RequestState {
    final long generation;
    final com.stupidbeauty.sisterfuture.utils.PerformanceStats arrival = new com.stupidbeauty.sisterfuture.utils.PerformanceStats();
    final com.stupidbeauty.sisterfuture.utils.PerformanceStats queue = new com.stupidbeauty.sisterfuture.utils.PerformanceStats();
    final com.stupidbeauty.sisterfuture.utils.PerformanceStats handling = new com.stupidbeauty.sisterfuture.utils.PerformanceStats();
    long lastArrival;
    synchronized void received(long now) {
      if (lastArrival != 0) arrival.record(now - lastArrival);
      lastArrival = now;
    }
    void report(boolean force) {
      arrival.report("stream_callback_gap", force);
      queue.report("stream_ui_queue", force);
      handling.report("stream_ui_handling", force);
    }
    final ContextManager context;
    final ToolManager tools;
    final Map<Integer, String> originalIds = new HashMap<>();
    final Map<String, Function> arguments = new java.util.LinkedHashMap<>();
    RequestState(ContextManager context, ToolManager tools, long generation) {
      this.context = context; this.tools = tools; this.generation = generation;
    }
  }
  // UI-facing context; in-flight requests retain their original owner and generation.
  private ContextManager contextManager;
  private MessageAdapter messageAdapter;
  @BindView(R.id.articleListmy_recycler_view) RecyclerView articleListmyRecyclerView;
  private static final String DEFAULT_INPUT_TEXT = "君不见，黄河之水天上来，奔流到海不复回，君不见，高堂明镜悲白发，朝如青丝暮成雪，人生得意须尽欢，莫使金樽空对月";

  private StringBuilder accumulatedAnswer = new StringBuilder();

  private ActivityResultLauncher<Intent> imagePickerLauncher;
  private String currentImageBase64 = null;
  private String currentImagePath = null;  // WanxiangImage 工具支持参考图片：图片本地缓存路径
private String currentImageRemoteUrl = null;
private String currentImageOssObjectKey = null;
private long currentImageUrlExpiresAt = 0L;
private volatile boolean isImageProcessing = false;
  private String currentVideoPath = null;
  private String currentVideoMimeType = null;
  private String currentVideoRemoteUrl = null;
  private String currentVideoOssObjectKey = null;
  private long currentVideoUrlExpiresAt = 0L;
  private volatile boolean isVideoProcessing = false;
  private volatile int mediaSelectionGeneration = 0;
  @BindView(R.id.uploadImageButton) Button uploadImageButton;
  @BindView(R.id.resetContextButton) Button resetContextButton;

  private TongYiClient tongYiClient;
  private boolean isTtsSpeaking = false;

  private MediaPlayer mediaPlayer;
  private boolean voiceEndDetected=false;

  private TextToSpeech mTts;

  private PermissionManager permissionManager;

  private static final int LanServicePort =10471;
  private String voiceRecognizeResultString;
  private Vibrator vibrator;
  @BindView(R.id.sendButtonn2) Button sendButtonn2;
  @BindView(R.id.commandRecognizebutton2) Button commandRecognizebutton2;
  // #984456397942 取消本次大模型请求按钮（仅遮挡层存续期可见）
  @BindView(R.id.cancelRequestButton) Button cancelRequestButton;
  @BindView(R.id.thinking_overlay) TextView thinking_overlay;
  @BindView(R.id.progressBar) ProgressBar progressBar;
  int ret = 0;
  private static final String TAG="SisterFutureActivity";

  private SpeechRecognizer mIat;


	@BindView(R.id.volumeIndicatorprogressBar) ProgressBar volumeIndicatorprogressBar;
	@BindView(R.id.recognizeResulttextView) EditText recognizeResulttextView;

  private boolean isDeadlockRescueMode = false;

  private int rateLimitRetryCount = 0;
  private static final int MAX_RATE_LIMIT_RETRIES = 3;

  /**
   * #979911781122 读取当前生效的单轮工具调用上限（配置项 max_consecutive_tool_calls）。
   * 未配置时回落 ConfigItemManager 注册默认值（与原 MAX_TOOL_CALL_HOPS=8 一致，零回归）。
   */
  private int getMaxToolCallHops()
  {
    return com.stupidbeauty.sisterfuture.manager.ConfigItemManager.getInstance(this)
      .getInt(com.stupidbeauty.sisterfuture.manager.ConfigItemManager.KEY_MAX_CONSECUTIVE_TOOL_CALLS);
  }

  // A group of tool calls returned by one model response counts as one hop.
  private static final int MAX_TOOL_CALL_HOPS = 8;
  private static final int MAX_CONSECUTIVE_TOOL_ERROR_HOPS = 3;
  // #954854031072 上下文超长时最多自动压缩几次，避免无限循环
  private static final int MAX_CONTEXT_COMPRESSION_RETRIES = 2;
  /**
   * #955250392096 上下文超长时单次自动压缩的总时长预算（毫秒）。
   * 与 AutoCompressionStartup.TIME_BUDGET_MS 保持一致：到点必须结束并提交已有成果，
   * 不等所有片段全部跑完（否则 266 段要跑 2 小时，主人干等）。
   */
  private static final long CONTEXT_COMPRESSION_TIME_BUDGET_MS = 60_000L;
  private int contextCompressionRetryCount = 0;
  private int toolCallHopCount = 0;
  private int consecutiveToolErrorHops = 0;
  private final TurnUsageTracker turnUsageTracker = new TurnUsageTracker();
  private final Map<Long, String> finalAssistantMessageIds = new HashMap<>();
  private volatile long activeUsageTurnId = 0L;

  private volatile long currentRequestId = 0;
  private volatile long lastSuccessRequestId = 0;
  private static final int FTP_SERVER_PORT = 2123;
  private BuiltinFtpServer builtinFtpServer = null;
  private BuiltinFtpServerErrorListener builtinFtpServerErrorListener = null;


	@Override
	public void onInit(int arg0)
	{

  }

  private void accumulateToolCalls(List<ToolCall> calls, Map<Integer, String> indexToOriginalIdMap, Map<String, Function> partialToolArgs)
  {
    for (ToolCall call : calls)
    {
      if (call == null || call.getFunction() == null) continue;

      int index = call.getIndex();

      if (call.getId() != null && !call.getId().trim().isEmpty())
      {
        indexToOriginalIdMap.put(index, call.getId());
      }

      String originalId = indexToOriginalIdMap.get(index);
      if (originalId == null)
      {
        originalId = "fallback_" + index + "_" + (call.getFunction().getName() != null ? call.getFunction().getName() : "");
        indexToOriginalIdMap.put(index, originalId);
      }

      Function func = call.getFunction();
      Function existing = partialToolArgs.get(originalId);

      if (existing == null)
      {
        existing = new Function();
        existing.setName(func.getName());
        existing.setArguments("");
      }

      String newChunk = func.getArguments() != null ? func.getArguments() : "";
      existing.setArguments(existing.getArguments() + newChunk);
      partialToolArgs.put(originalId, existing);
    }
  }

  private List<ToolCall> getFinalToolCalls(Map<Integer, String> indexToOriginalIdMap, Map<String, Function> partialToolArgs)
  {
    List<ToolCall> result = new ArrayList<>();
    for (Map.Entry<String, Function> entry : partialToolArgs.entrySet())
    {
      int index = -1;
      for (Map.Entry<Integer, String> mapEntry : indexToOriginalIdMap.entrySet())
      {
        if (mapEntry.getValue().equals(entry.getKey()))
        {
          index = mapEntry.getKey();
          break;
        }
      }

      ToolCall call = new ToolCall();
      call.setId(entry.getKey());
      call.setType("function");
      call.setIndex(index);
      call.setFunction(entry.getValue());
      result.add(call);
    }
    return result;
  }

  private void clearAccumulatedToolCalls()
  {
    partialToolArgs.clear();
  }

  public void stopRecordbutton2()
  {
    vibrator = (Vibrator) this.getSystemService(VIBRATOR_SERVICE);
    vibrator.vibrate( 100);

    if (voiceEndDetected)
    {}
    else
    {
      mIat.stopListening();
    }

    volumeIndicatorprogressBar.setIndeterminate(true);
    volumeIndicatorprogressBar.setProgress(0);

    volumeIndicatorprogressBar.setVisibility(View.INVISIBLE);

    progressBar.setVisibility(View.VISIBLE);

    commandRecognizebutton2.setEnabled(false);
    commandRecognizebutton2.setVisibility(View.INVISIBLE);
  }

  public void commandRecognizebutton2startRecognize()
  {
    voiceEndDetected=false;

    vibrator = (Vibrator) this.getSystemService(VIBRATOR_SERVICE);
    vibrator.vibrate( 100);
    if (mIat==null)
    {
      mIat=SpeechRecognizer.createRecognizer(this,null);
    }

    if (!setParam())
    {
      return;
    }

    ret = mIat.startListening(mRecognizerListener);
    if (ret != ErrorCode.SUCCESS)
    {
      if (ret == ErrorCode.ERROR_COMPONENT_NOT_INSTALLED)
      {
      }
      else
      {
      }
    }
    volumeIndicatorprogressBar.setIndeterminate(false);
    progressBar.setVisibility(View.INVISIBLE);
    recognizeResulttextView.setText(R.string.empty);
  }

  public boolean setParam()
  {
    boolean result = false;
    String mEngineType = SpeechConstant.TYPE_CLOUD;
    mIat.setParameter(SpeechConstant.ENGINE_TYPE, mEngineType);
    mIat.setParameter(SpeechConstant.RESULT_TYPE, "json");

    if ("cloud".equalsIgnoreCase(mEngineType))
    {
      mIat.setParameter(SpeechConstant.DOMAIN,"iat");
      mIat.setParameter(SpeechConstant.LANGUAGE,"zh_cn");
      mIat.setParameter(SpeechConstant.ACCENT, "mandarin");
      result = true;
    }

    mIat.setParameter(SpeechConstant.AUDIO_FORMAT, "wav");
    mIat.setParameter(SpeechConstant.ASR_AUDIO_PATH, Environment.getExternalStorageDirectory() + "/msc/asr.wav");

    return result;
  }

  private void displayExistingContext()
  {
    List<JSONObject> history = contextManager.getHistory();
    for (JSONObject msg : history)
    {
      String role = msg.optString("role");
      Object contentObj = msg.opt("content");
      String toolCallId = msg.optString("tool_call_id");
      String messageId = msg.optString("id"); // #821166321034 从数据源读取 messageId
      JSONArray toolCalls = msg.optJSONArray("tool_calls");

      if ("tool".equals(role) && !toolCallId.isEmpty())
      {
        String toolName = msg.optString("name", "unknown_tool");
        String content = msg.optString("content");
        String displayText = "🛠️ 工具调用结果：" + toolName + "\n" + content;
        MessageItem item = new MessageItem(displayText, MessageType.TOOL_CALL_RESULT);
        try {
          JSONObject toolResult = new JSONObject(content);
          item.setAttachments(Attachment.fromJsonArray(toolResult.optJSONArray("attachments")));
        } catch (JSONException ignored) {
        }
        if (messageId != null && !messageId.isEmpty()) {
          item.setMessageId(messageId); // 设置正确的 messageId
        }
        messageAdapter.addMessage(item);
      }
      else if ("user".equals(role))
      {
        if (contentObj instanceof JSONArray)
        {
          JSONArray contentArray = (JSONArray) contentObj;
          StringBuilder textBuilder = new StringBuilder();
          String imageUrl = null;

          for (int i = 0; i < contentArray.length(); i++)
          {
            try
            {
              JSONObject item = contentArray.optJSONObject(i);
              if (item == null) continue;

              String type = item.optString("type");
              if ("text".equals(type))
              {
                textBuilder.append(item.optString("text"));
              }
              else if ("image_url".equals(type))
              {
                JSONObject imageUrlObj = item.optJSONObject("image_url");
                if (imageUrlObj != null)
                {
                  String url = imageUrlObj.optString("url");
                  if (url != null && url.startsWith("data:image/jpeg;base64,"))
                  {
                    int commaIndex = url.lastIndexOf(',');
                    if (commaIndex > 0) {
                      imageUrl = url.substring(commaIndex + 1);
                    } else {
                      imageUrl = url;
                    }
                  }
else if (url.startsWith("http:" + "/" + "/") || url.startsWith("https:" + "/" + "/"))
{
imageUrl = url;
}
                }
              }
            }
            catch (Exception e)
            {
              Log.e(TAG, "解析多模态消息失败", e);
            }
          }

          MessageItem item = new MessageItem(textBuilder.toString(), MessageType.USER, imageUrl);
          item.setAttachments(Attachment.fromJsonArray(msg.optJSONArray("local_attachments")));
          if (messageId != null && !messageId.isEmpty()) {
            item.setMessageId(messageId);
          }
          messageAdapter.addMessage(item);
        }
        else
        {
          String content = msg.optString("content");
          if (!content.isEmpty())
          {
            MessageItem item = new MessageItem(content, MessageType.USER);
            if (messageId != null && !messageId.isEmpty()) {
              item.setMessageId(messageId);
            }
            messageAdapter.addMessage(item);
          }
        }
      }
      else if ("assistant".equals(role))
      {
        if (toolCalls != null && toolCalls.length() > 0)
        {
          String assistantContent = msg.optString("content", "");
          StringBuilder callText = new StringBuilder();
          if (!assistantContent.trim().isEmpty())
          {
            callText.append(assistantContent).append("\n\n");
          }
          callText.append("🛠️ 正在调用工具：\n");
          for (int i = 0; i < toolCalls.length(); i++)
          {
            try
            {
              JSONObject toolCall = toolCalls.getJSONObject(i);
              JSONObject func = toolCall.optJSONObject("function");
              if (func != null)
              {
                String toolName = func.optString("name", "unknown");
                callText.append("- `").append(toolName).append("`").append("\n");
              }
            }
            catch (JSONException e)
            {
              Log.e(TAG, "解析工具调用失败", e);
            }
          }
          MessageItem item = new MessageItem(callText.toString(), MessageType.AI);
          if (messageId != null && !messageId.isEmpty()) {
            item.setMessageId(messageId);
          }
          messageAdapter.addMessage(item);
        }
        else if (!msg.optString("content").isEmpty())
        {
          MessageItem item = new MessageItem(msg.optString("content"), MessageType.AI);
          item.setModelUsage(ModelUsage.fromJson(
            msg.optJSONObject(ModelUsage.LOCAL_METADATA_KEY)));
          if (messageId != null && !messageId.isEmpty()) {
            item.setMessageId(messageId);
          }
          messageAdapter.addMessage(item);
        }
      }
    }

    checkAndResumeLastMessage();
  }

  private void checkAndResumeLastMessage()
  {
    List<JSONObject> history = contextManager.getHistory();
    if (history == null || history.isEmpty())
    {
      return;
    }

    JSONObject lastMsg = history.get(history.size() - 1);
    String role = lastMsg.optString("role", "");
    String toolCallId = lastMsg.optString("tool_call_id", "");

    boolean shouldResume = false;

    if ("user".equals(role))
    {
      shouldResume = true;
    }
    else if ("tool".equals(role) && !toolCallId.isEmpty())
    {
      shouldResume = true;
    }

    if (shouldResume)
    {
      new Handler(Looper.getMainLooper()).postDelayed(() ->
      {
        sendChatRequestTongYi();
      }, 500);
    }
  }

  public void sendMessageToSister(String message)
  {
    if (isVideoProcessing)
    {
      Toast.makeText(this, "视频仍在处理中，请稍候", Toast.LENGTH_SHORT).show();
      return;
    }
    if (message == null || message.trim().isEmpty())
    {
      if ((currentImageBase64 == null || currentImageBase64.isEmpty())
          && (currentVideoPath == null || currentVideoPath.isEmpty()))
      {
        return;
      }
    }

    // A real user message starts a new autonomous tool-call chain.
    resetToolCallHopGuard("user_message", activeUsageTurnId);

    boolean hasImage = (currentImageBase64 != null && !currentImageBase64.isEmpty());
    boolean hasVideo = (currentVideoPath != null && !currentVideoPath.isEmpty()
        && currentVideoRemoteUrl != null && !currentVideoRemoteUrl.isEmpty());

    if (hasImage || hasVideo)
    {
      try
      {
        JSONArray contentArray = new JSONArray();

        if (message != null && !message.trim().isEmpty())
        {
          JSONObject textContent = new JSONObject();
          textContent.put("type", "text");
          textContent.put("text", message);
          contentArray.put(textContent);
        }

        if (hasImage)
        {
          JSONObject imageContent = new JSONObject();
          imageContent.put("type", "image_url");

          JSONObject imageUrl = new JSONObject();
          if (currentImageRemoteUrl != null && !currentImageRemoteUrl.isEmpty()) { imageUrl.put("url", currentImageRemoteUrl); } else { imageUrl.put("url", "data:image/jpeg;base64," + currentImageBase64); }
          imageContent.put("image_url", imageUrl);
          contentArray.put(imageContent);
        }

        if (hasVideo)
        {
          JSONObject videoContent = new JSONObject();
          videoContent.put("type", "video_url");
          videoContent.put("video_url", new JSONObject()
            .put("url", currentVideoRemoteUrl)
            .put("fps", 5));
          contentArray.put(videoContent);
        }

        JSONObject userMessage = new JSONObject();
        userMessage.put("role", "user");
        userMessage.put("content", contentArray);

        List<Attachment> uiAttachments = new ArrayList<>();
        if (hasVideo)
        {
          JSONObject videoAttachmentJson = buildLocalVideoAttachment(currentVideoPath, currentVideoMimeType,
            currentVideoOssObjectKey, currentVideoUrlExpiresAt);
          userMessage.put("local_attachments", new JSONArray().put(videoAttachmentJson));
          uiAttachments = Attachment.fromJsonArray(userMessage.optJSONArray("local_attachments"));
        }

        contextManager.addRawMessage(userMessage);

        MessageItem displayedMessage = new MessageItem(message != null ? message : "", MessageType.USER, hasImage ? currentImageBase64 : null);
        displayedMessage.setAttachments(uiAttachments);
        messageAdapter.addMessage(displayedMessage);

        // 🔥 新增：把图片本地路径作为独立文本消息追加（供 wanxiangImage 等工具使用）
        if (currentImagePath != null)
        {
          contextManager.addUserMessage(currentImagePath);
        }
        if (currentVideoPath != null)
        {
          contextManager.addUserMessage("视频本地路径：" + currentVideoPath);
        }

        currentImageBase64 = null;
        currentImagePath = null;
        currentVideoPath = null;
        currentVideoMimeType = null;
        currentVideoRemoteUrl = null;
        currentVideoOssObjectKey = null;
        currentVideoUrlExpiresAt = 0L;

        scrollToBottom();

        if (isDeadlockRescueMode) {
          return;
        }

        if (guideManager != null && guideManager.isEmptyAccessPointList())
        {
          guideManager.processWithGuideLogic(message != null ? message : "", new GuideManager.ChatCallback()
          {
            @Override
            public void onResponse(String response) {
              runOnUiThread(() -> {
                messageAdapter.addMessage(new MessageItem(response, MessageType.AI));
                scrollToBottom();
                ttsSayReply(response);
                if (response.contains("✅")) {
                  FileLogger.i(TAG, "✅ [BACKUP_AP_CREATED] 备用接入点配置成功，退出救援模式");
                  isDeadlockRescueMode = false;
                  modelAccessPointManager.resetFailureCount();
                }
              });
            }

            @Override
            public void onError(String error) {
              runOnUiThread(() -> {
                messageAdapter.addMessage(new MessageItem(error, MessageType.AI));
                scrollToBottom();
              });
            }
          });
          return;
        }

        startNewUsageTurn();
        sendChatRequestTongYi();
      }
      catch (JSONException e)
      {
        runOnUiThread(() -> {
          Toast.makeText(SisterFutureActivity.this, "❌ 构建消息失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
        });
      }
    }
    else
    {
      messageAdapter.addMessage(new MessageItem(message, MessageType.USER));
      contextManager.addUserMessage(message);

      if (isDeadlockRescueMode) {
        guideManager.handleDeadlockRescueApiKey(message, new GuideManager.ChatCallback() {
          @Override
          public void onResponse(String response) {
            runOnUiThread(() -> {
              messageAdapter.addMessage(new MessageItem(response, MessageType.AI));
              scrollToBottom();
              ttsSayReply(response);
              if (response.contains("✅")) {
                FileLogger.i(TAG, "✅ [BACKUP_AP_CREATED] 备用接入点配置成功，退出救援模式");
                isDeadlockRescueMode = false;
                modelAccessPointManager.resetFailureCount();
              }
            });
          }

          @Override
          public void onError(String error) {
            runOnUiThread(() -> {
              messageAdapter.addMessage(new MessageItem(error, MessageType.AI));
              scrollToBottom();
            });
          }
        });
        return;
      }

      if (guideManager != null && guideManager.isEmptyAccessPointList())
      {
        guideManager.processWithGuideLogic(message, new GuideManager.ChatCallback()
        {
          @Override
          public void onResponse(String message)
          {
            runOnUiThread(() ->
            {
              messageAdapter.addMessage(new MessageItem(message, MessageType.AI));
              scrollToBottom();
              ttsSayReply(message);
            });
          }

          @Override
          public void onError(String error)
          {
            runOnUiThread(() ->
            {
              messageAdapter.addMessage(new MessageItem(error, MessageType.AI));
              scrollToBottom();
            });
          }
        });
        return;
      }

      startNewUsageTurn();
      sendChatRequestTongYi();
    }
  }

  @OnClick(R.id.sendButtonn2)
  public void sendButtonn2()
  {
    if (isVideoProcessing)
    {
      Toast.makeText(this, "视频正在上传，请稍候", Toast.LENGTH_SHORT).show();
      return;
    }
    voiceRecognizeResultString = recognizeResulttextView.getText().toString();
    sendMessageToSister(voiceRecognizeResultString);
    recognizeResulttextView.setText("");
  }

  @OnClick(R.id.resetContextButton)
  public void resetConversationContextFromUi()
  {
    // #925477039795: open the paged picker immediately. It reads the first page in the
    // background instead of computing every session title before any dialog appears,
    // which is what made this button feel frozen once many sessions existed.
    SessionPickerDialog.show(this, sessionManager.getCurrentSession().getId(), sessionId -> {
      if (isFinishing() || isDestroyed()) return;
      if (sessionId == null) {
        // The positive button was pressed: create a new session.
        confirmSessionChange(this::forceResetConversationContext);
        return;
      }
      if (sessionId.equals(sessionManager.getCurrentSession().getId())) return;
      confirmSessionChange(() -> {
        // Re-check after the confirmation dialog: the session may have changed meanwhile.
        if (isFinishing() || isDestroyed()) return;
        try {
          activateSession(sessionManager.switchSession(sessionId));
          Toast.makeText(this, "已切换会话", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
          // switchSession only fails when the session is gone; keep the current history.
          Toast.makeText(this, "切换失败，原历史保留", Toast.LENGTH_LONG).show();
        }
      });
    });
  }

  private void confirmSessionChange(Runnable action) {
    final long generation = sessionGeneration;
    new AlertDialog.Builder(this).setTitle("切换会话")
      .setMessage("历史会保留，旧请求不再自动续接。未发送的文字和附件将清空。")
      .setNegativeButton("取消", null)
      .setPositiveButton("继续", (dialog, which) -> {
        if (generation == sessionGeneration) action.run();
      }).show();
  }

  private void forceResetConversationContext()
  {
    try { startNewSessionFrom(contextManager); }
    catch (Exception e) { Toast.makeText(this, "创建会话失败，原历史保留", Toast.LENGTH_LONG).show(); }
  }

  private String startNewSessionFrom(ContextManager source)
  {
    SessionManager.Session next = sessionManager.startNewSession(source);
    activateSession(next);
    Toast.makeText(this, "已开启新会话，旧历史保留", Toast.LENGTH_SHORT).show();
    return next.getId();
  }

  private void activateSession(SessionManager.Session next)
  {
    sessionGeneration++;
    contextManager = next.getContextManager();
    initTools();
    messageAdapter.setContextManager(contextManager);
    activeUsageTurnId = 0L;
    messageAdapter.refreshFromDataSource();

    // #931556791397 切换会话后自动滚动到消息末尾
    scrollToBottom();

    accumulatedAnswer.setLength(0);
    partialToolArgs.clear();
    indexToOriginalIdMap.clear();
    currentImageBase64 = null;
    currentImagePath = null;
    deletePendingVideo();
    currentVideoPath = null;
    currentVideoMimeType = null;
    currentVideoRemoteUrl = null;
    currentVideoOssObjectKey = null;
    currentVideoUrlExpiresAt = 0L;
    isVideoProcessing = false;
    sendButtonn2.setEnabled(true);
    mediaSelectionGeneration++;
    uploadImageButton.setAlpha(1.0f);

    voiceRecognizeResultString = "";
    recognizeResulttextView.setText("");
    resetToolCallHopGuard("session_changed", 0L);
    rateLimitRetryCount = 0;
    repeatDetectionManager.reset();
    hideThinkingOverlay();
  }

  /**
   * #984456397942 取消本次大模型请求。
   * 仅在遮挡层存续期（请求已发出、尚未收到任何数据）可用；
   * 流式接收过程中的取消不在本次范围。
   */
  @OnClick(R.id.cancelRequestButton)
  public void cancelRequestButton()
  {
    if (tongYiClient == null)
    {
      return;
    }

    FileLogger.i(TAG, "🛑 [USER_CANCEL] 主人点击取消按钮");
    tongYiClient.cancelCurrentRequest();
    hideThinkingOverlay();
  }

  @OnClick(R.id.uploadImageButton)
  public void onUploadImageButton()
  {
    if (isVideoProcessing)
    {
      Toast.makeText(this, "视频仍在处理中，请稍候", Toast.LENGTH_SHORT).show();
      return;
    }
    deletePendingVideo();
    mediaSelectionGeneration++;
    if (currentImageBase64 != null)
    {
      currentImageBase64 = null;
    }
    currentImagePath = null;
    isImageProcessing = false;
    currentImageUrlExpiresAt = 0L;
    currentImageOssObjectKey = null;
    currentImageRemoteUrl = null;
    currentVideoPath = null;
    currentVideoMimeType = null;
    currentVideoRemoteUrl = null;
    currentVideoOssObjectKey = null;
    currentVideoUrlExpiresAt = 0L;
    openMediaPicker();
  }

  private void sendChatRequest()
  {
    logToolHopDiagnostic("alternate_send_entry", activeUsageTurnId, null, "");
    recognizeResulttextView.setText("");

    if (guideManager != null && guideManager.isEmptyAccessPointList())
    {
      guideManager.processWithGuideLogic(voiceRecognizeResultString, new GuideManager.ChatCallback()
      {
        @Override
        public void onResponse(String message)
        {
          runOnUiThread(() ->
          {
            messageAdapter.addMessage(new MessageItem(message, MessageType.AI));
            scrollToBottom();
            ttsSayReply(message);
          });
        }

        @Override
        public void onError(String error)
        {
          runOnUiThread(() ->
          {
            messageAdapter.addMessage(new MessageItem(error, MessageType.AI));
            scrollToBottom();
          });
        }
      });
      return;
    }

    startNewUsageTurn();
    sendChatRequestTongYi();
  }

  protected void reportOperationFail(String string)
  {
    Toast.makeText(SisterFutureApplication.getAppContext(), string, Toast.LENGTH_LONG).show();
  }

  private void showThinkingOverlay()
  {
    runOnUiThread(new Runnable()
    {
      @Override
      public void run()
      {
        ModelAccessPoint currentAp = modelAccessPointManager.getCurrentAccessPoint();
        thinking_overlay.setText(currentAp.getName() + " is thinking...");

        cancelRequestButton.setVisibility(View.VISIBLE);
        thinking_overlay.setVisibility(View.VISIBLE);
        recognizeResulttextView.setEnabled(false);
        sendButtonn2.setEnabled(false);
        commandRecognizebutton2.setEnabled(false);

        SisterFutureService.updateNotificationStatus(SisterFutureActivity.this, "正在思考中...");
      }
    });
  }

  private void hideThinkingOverlay()
  {
    runOnUiThread(new Runnable()
    {
      @Override
      public void run()
      {
        cancelRequestButton.setVisibility(View.GONE);
        thinking_overlay.setVisibility(View.GONE);
        recognizeResulttextView.setEnabled(true);
        sendButtonn2.setEnabled(true);
        commandRecognizebutton2.setEnabled(true);
      }
    });
  }


  private void handleContextLengthError(String errorMessage, final boolean isRetry,
                                        long usageTurnId)
  {
    runOnUiThread(() ->
    {
      if (usageTurnId != activeUsageTurnId || turnContexts.get(usageTurnId) != contextManager) return;
      // #955250392096 errorMessage 是服务端原始 JSON（含 request_id / http_code 等），
      // 直接展示给主人很难看懂。原始内容只进日志，界面只给可读文案。
      FileLogger.i(TAG, "📄 [OVERLONG_DETAIL] 上下文超长原始错误：" + errorMessage);
      String displayMessage = "⚠️ 上下文超出模型窗口，正在自动压缩后重试";
      messageAdapter.addMessage(new MessageItem(displayMessage, MessageType.AI));
      scrollToBottom();
      ttsSayReply("上下文超长，自动缩短后重试");

      // #954854031072 已有压缩在进行中 → 告知主人「正在压缩」，不重复发起（避免 beginCompression 抛异常）
      if (contextManager.isCompressionInProgress())
      {
        FileLogger.i(TAG, "🗜️ [OVERLONG_COMPRESS] 已有压缩在进行中，本次不再重复发起");
        // #955250392096 先明确告知主人上限，避免以为要等 2 小时。
        String compressingHint = "🗜️ 上下文正在压缩中（单次最多 "
          + (CONTEXT_COMPRESSION_TIME_BUDGET_MS / 1000)
          + " 秒，到点会提交已完成的部分结果）";
        messageAdapter.addMessage(new MessageItem(compressingHint, MessageType.AI));
        scrollToBottom();
        Toast.makeText(SisterFutureActivity.this, compressingHint, Toast.LENGTH_SHORT).show();
        return;
      }

      // #954854031072 上下文超长 → 先尝试自动压缩一次，压缩失败再回退到减少轮次
      if (contextCompressionRetryCount < MAX_CONTEXT_COMPRESSION_RETRIES && isRetry)
      {
        contextCompressionRetryCount++;
        FileLogger.i(TAG, "🗜️ [OVERLONG_COMPRESS] 上下文超长，触发自动压缩 | attempt="
          + contextCompressionRetryCount + "/" + MAX_CONTEXT_COMPRESSION_RETRIES);
        new ContextCompressionController(contextManager, modelAccessPointManager)
          .compressAsync("上下文超长", new ContextCompressionController.Feedback() {
            @Override
            public void onCompressionStarted(String reason) {
              runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                messageAdapter.addMessage(new MessageItem("🗜️ 上下文超长，正在压缩上下文…", MessageType.AI));
                scrollToBottom();
                Toast.makeText(SisterFutureActivity.this, "上下文超长，正在压缩上下文…", Toast.LENGTH_SHORT).show();
              });
            }

            @Override
            public void onCompressionFinished(int coveredMessages, String status) {
              runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                // 先刷新（让压缩后的短历史生效），再追加提示，避免提示被刷新清掉。
                messageAdapter.refreshFromDataSource();
                messageAdapter.addMessage(new MessageItem(
                  "✅ 上下文压缩完成，已压缩 " + coveredMessages + " 条历史消息"
                    + ("partial".equals(status)
                       ? "（已达单次时长上限，本次提交已完成部分；若仍超长，再次请求会自动继续累积）"
                       : ""), MessageType.AI));
                scrollToBottom();
                Toast.makeText(SisterFutureActivity.this,
                  "上下文压缩完成，已压缩 " + coveredMessages + " 条历史消息", Toast.LENGTH_SHORT).show();
                contextCompressionRetryCount = 0;
                sendChatRequestTongYi(usageTurnId);
              });
            }

            @Override
            public void onCompressionFailed(String message) {
              runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                messageAdapter.addMessage(new MessageItem(
                  "⚠️ 上下文压缩失败（" + message + "），改用减少轮次方式重试", MessageType.AI));
                scrollToBottom();
                retryWithFewerRounds(usageTurnId, isRetry);
              });
            }
          }, CONTEXT_COMPRESSION_TIME_BUDGET_MS);
        return;
      }

      retryWithFewerRounds(usageTurnId, isRetry);
    });
  }

  /** Fallback path when compression is unavailable: drop the oldest rounds and retry once. */
  private void retryWithFewerRounds(long usageTurnId, boolean isRetry) {
    runOnUiThread(() -> {
      if (!contextManager.decreaseMaxRounds()) {
        messageAdapter.addMessage(new MessageItem("当前完整轮次仍超限，已停止重试；原历史保留。可新建会话或减少本次输入。", MessageType.AI));
        finishUsageTurnWithoutFinalMessage(usageTurnId);
        return;
      }

      if (isRetry)
      {
        sendChatRequestTongYi(usageTurnId);
      }
    });
  }

  private void sendChatRequestTongYi()
  {
    if (activeUsageTurnId <= 0L)
    {
      activeUsageTurnId = turnUsageTracker.startTurn();
    }
    sendChatRequestTongYi(activeUsageTurnId);
  }

  private void sendChatRequestTongYi(long usageTurnId)
  {
    if (Looper.myLooper() != Looper.getMainLooper()) {
      runOnUiThread(() -> sendChatRequestTongYi(usageTurnId));
      return;
    }
    if (usageTurnId > 0L && usageTurnId != activeUsageTurnId) return;
    if (usageTurnId > 0L && turnContexts.containsKey(usageTurnId)
        && turnContexts.get(usageTurnId) != contextManager) return;
    final RequestState requestState = new RequestState(contextManager, toolManager, sessionGeneration);
    final long requestUsageTurnId = usageTurnId > 0L
      ? usageTurnId
      : turnUsageTracker.startTurn();
    turnContexts.putIfAbsent(requestUsageTurnId, requestState.context);
    final long requestId = System.currentTimeMillis();
    currentRequestId = requestId;
    logToolHopDiagnostic("request_start", requestUsageTurnId, null,
      "requestId=" + requestId);

    SisterFutureService.updateNotificationStatus(this, "正在发送请求...");

    if (modelAccessPointManager.checkFailureThreshold()) {
      isDeadlockRescueMode = true;
      runOnUiThread(() -> {
        Toast.makeText(SisterFutureActivity.this,
          "⚠️ 所有接入点连续失败，正在启动备用接入点配置向导...",
          Toast.LENGTH_LONG).show();

        guideManager.showAddAccessPointGuideForDeadlock(new GuideManager.ChatCallback() {
          @Override
          public void onResponse(String message) {
            if ((contextManager != requestState.context || requestState.generation != sessionGeneration)) return;
            messageAdapter.addMessage(new MessageItem(message, MessageType.AI));
            scrollToBottom();
            ttsSayReply(message);
            if (message.contains("✅")) {
              FileLogger.i(TAG, "✅ [BACKUP_AP_CREATED] 备用接入点配置成功，退出救援模式");
              isDeadlockRescueMode = false;
              modelAccessPointManager.resetFailureCount();
            }
          }

          @Override
          public void onError(String error) {
            if ((contextManager != requestState.context || requestState.generation != sessionGeneration)) return;
            messageAdapter.addMessage(new MessageItem(error, MessageType.AI));
            scrollToBottom();
          }
        });
        finishUsageTurnWithoutFinalMessage(requestUsageTurnId);
      });
      return;
    }

    if (voiceRecognizeResultString != null && !voiceRecognizeResultString.isEmpty())
    {
      accumulatedAnswer.setLength(0);
      final StringBuilder responseAccumulator = new StringBuilder();
      showThinkingOverlay();

      List<JSONObject> cleanedHistory = contextManager.getRequestMessages();
      JSONArray historyArray = new JSONArray(cleanedHistory);
      JSONArray messagesArray = new JSONArray();

      try
      {
        JSONObject systemMsg = new JSONObject();
        systemMsg.put("role", "system");
        String enhancedSystemPrompt = buildEnhancedSystemPrompt(toolManager, this);
        systemMsg.put("content", enhancedSystemPrompt);
        messagesArray.put(systemMsg);

        for (int i = 0; i < historyArray.length(); i++)
        {
          messagesArray.put(historyArray.getJSONObject(i));
        }
      }
      catch (Exception e)
      {
        e.printStackTrace();

        try
        {
          messagesArray = new JSONArray();
          String enhancedSystemPrompt = buildEnhancedSystemPrompt(toolManager, this);

          messagesArray.put(new JSONObject().put("role", "system").put("content", enhancedSystemPrompt));
          messagesArray.put(new JSONObject().put("role", "user").put("content", voiceRecognizeResultString));
        }
        catch (Exception ignored)
        {
        }
      }

      // #5030【救援模式】遍历消息列表，检查所有 tool_call 的 arguments
      FileLogger.i(TAG, "🔍 [RESCUE_DEBUG] 开始检查消息列表中的 tool_call arguments | 消息总数：" + messagesArray.length());

      boolean hasImageInContext = false;
      int imageMessageIndex = -1;

      for (int i = 0; i < messagesArray.length(); i++)
      {
        try
        {
          JSONObject msg = messagesArray.getJSONObject(i);
          String role = msg.optString("role", "unknown");

          if ("user".equals(role)) {
            Object contentObj = msg.opt("content");
            if (contentObj instanceof JSONArray) {
              JSONArray contentArray = (JSONArray) contentObj;
              for (int j = 0; j < contentArray.length(); j++) {
                JSONObject item = contentArray.optJSONObject(j);
                if (item != null && "image_url".equals(item.optString("type"))) {
                  hasImageInContext = true;
                  imageMessageIndex = i;

                  JSONObject imageUrl = item.optJSONObject("image_url");
                  if (imageUrl != null) {
                    String url = imageUrl.optString("url", "");
                    if (url.startsWith("data:image/jpeg;base64,")) {
                      int commaIndex = url.lastIndexOf(',');
                      String base64 = (commaIndex > 0) ? url.substring(commaIndex + 1) : url;
                      String preview = base64.length() > 50 ? base64.substring(0, 50) + "..." : base64;
                      FileLogger.i(TAG, "🖼️ [IMAGE_IN_CONTEXT] 检测到图片消息 | 位置=" + i + " | Base64 长度=" + base64.length() + " | 前 50 字符：" + preview);
                    }
                  }
                  break;
                }
              }
            }
          }

          if ("tool".equals(role))
          {
            String toolCallId = msg.optString("tool_call_id", "unknown");
            String toolName = msg.optString("name", "unknown_tool");
            String content = msg.optString("content", "");

            try
            {
              new JSONObject(content);
            }
            catch (JSONException e)
            {
            }
          }

          if ("assistant".equals(role))
          {
            JSONArray toolCalls = msg.optJSONArray("tool_calls");
            if (toolCalls != null && toolCalls.length() > 0)
            {
              for (int j = 0; j < toolCalls.length(); j++)
              {
                JSONObject toolCall = toolCalls.getJSONObject(j);
                String id = toolCall.optString("id", "unknown");
                JSONObject func = toolCall.optJSONObject("function");

                if (func != null)
                {
                  String funcName = func.optString("name", "unknown_function");
                  String args = func.optString("arguments", "");

                  try
                  {
                    new JSONObject(args);
                  }
                  catch (JSONException e)
                  {
                    FileLogger.e(TAG, "      ❌ [JSON_INVALID] 解析失败：" + e.getMessage());
                  }
                }
              }
            }
          }
        }
        catch (JSONException e)
        {
          FileLogger.e(TAG, "❌ [PARSE_ERROR] 解析消息 #" + i + " 失败", e);
        }
      }

      if (hasImageInContext) {
        FileLogger.i(TAG, "✅ [IMAGE_CONFIRMED] 图片消息已确认存在于上下文中 | 总消息数=" + messagesArray.length());
      } else {
        FileLogger.w(TAG, "⚠️ [IMAGE_MISSING] 上下文中未检测到图片消息 | 总消息数=" + messagesArray.length());
      }

      FileLogger.i(TAG, "🔍 [RESCUE_DEBUG] 消息列表检查完成");

      // 生成预留消息 ID
      String currentReservedMessageId = contextManager.reserveMessageId();
      logToolHopDiagnostic("request_bound", requestUsageTurnId, currentReservedMessageId,
        "requestId=" + requestId);
      FileLogger.i(TAG, "🔗 [RESERVE_ID] 已生成预留消息 ID | requestId=" + requestId + " | messageId=" + currentReservedMessageId);

      turnUsageTracker.beginRequest(requestUsageTurnId);
      tongYiClient.sendChatRequest(messagesArray, true, new OnResponseListener()
      {
        @Override
        public void onResponse(String response)
        {
          final long receivedAt = System.nanoTime();
          requestState.received(receivedAt);
          runOnUiThread(() -> {
            long startedAt = System.nanoTime();
            requestState.queue.record(startedAt - receivedAt);
            try {
            if ((contextManager == requestState.context && requestState.generation == sessionGeneration)) {
              hideThinkingOverlay();
              SisterFutureService.updateNotificationStatus(SisterFutureActivity.this, "正在生成回复...");
              lastSuccessRequestId = requestId;
            }
            parseTongYiResponse(response, currentReservedMessageId,
              requestUsageTurnId, responseAccumulator, requestState);
            } finally {
              requestState.handling.record(System.nanoTime() - startedAt);
              requestState.report(false);
            }
          });
        }

        @Override
        public void onUsage(ModelUsage usage)
        {
          ModelUsage aggregateUsage = turnUsageTracker.completeRequest(requestUsageTurnId, usage);
          FileLogger.i(TAG, "📊 [MODEL_USAGE] turnId=" + requestUsageTurnId
            + " | " + (aggregateUsage != null ? aggregateUsage.buildCompactSummary() : "无数据"));
          runOnUiThread(() -> {
            attachTurnUsageToFinalMessage(requestUsageTurnId);
            requestState.report(true);
          });
        }

        @Override
        public void onError(Exception error)
        {
          runOnUiThread(() -> {
          requestState.report(true);
          if ((contextManager != requestState.context || requestState.generation != sessionGeneration)) {
            requestState.context.discardReservedMessageId(currentReservedMessageId);
            runOnUiThread(() -> finishUsageTurnWithoutFinalMessage(requestUsageTurnId));
            return;
          }
          FileLogger.d(TAG, "❌ [ERROR_CHECK] 请求 #" + requestId + " 错误 | lastSuccessRequestId=" + lastSuccessRequestId + " | 忽略=" + (requestId < lastSuccessRequestId));

          if (requestId < lastSuccessRequestId) {
            FileLogger.w(TAG, "⚠️ [IGNORED] 忽略旧请求 #" + requestId + " 的错误回调（lastSuccessRequestId=" + lastSuccessRequestId + "）");
            runOnUiThread(() -> finishUsageTurnWithoutFinalMessage(requestUsageTurnId));
            return;
          }

          String errorType = error.getClass().getSimpleName();
          String errorMsg = error.getMessage();

          // #984456397942 主人主动取消：不重试、不计入接入点失败、不在会话中留痕
          if (error instanceof TongYiClient.UserCancelledException)
          {
            FileLogger.i(TAG, "🛑 [USER_CANCEL] 主人已取消本次请求，不重试、不计失败 | requestId=" + requestId);
            hideThinkingOverlay();
            SisterFutureService.updateNotificationStatus(SisterFutureActivity.this, "已取消");
            requestState.context.discardReservedMessageId(currentReservedMessageId);
            finishUsageTurnWithoutFinalMessage(requestUsageTurnId);
            return;
          }
          FileLogger.e(TAG, "❌ [AI_ERROR] AI 响应错误 | 错误类型=" + errorType + " | 错误信息=" + errorMsg);

          FileLogger.e(TAG, "请求出错：" + errorType + " - " + errorMsg);
          hideThinkingOverlay();

          // #11 审核意见修复：恢复通知栏更新
          SisterFutureService.updateNotificationStatus(SisterFutureActivity.this, "请求出错，请重试");

          boolean isAccessPointUnavailable = false;

          if (error instanceof TongYiClient.AccessPointUnavailableException)
          {
            FileLogger.d(TAG, "接入点不可用异常，准备切换");
            isAccessPointUnavailable = true;
          }
          else if (error instanceof TongYiClient.RateLimitException) {
            FileLogger.w(TAG, "⚠️ [RATE_LIMIT] 限流错误，等待后重试 #" + rateLimitRetryCount);
            handleRateLimitError(requestUsageTurnId);
            return;
          }
          else if (error instanceof TongYiClient.ResponseException)
          {
            TongYiClient.ResponseException responseException = (TongYiClient.ResponseException) error;
            Response response = responseException.getResponse();
            if (response != null) {
              int statusCode = response.code();
              FileLogger.d(TAG, "HTTP 响应异常，状态码：" + statusCode);

              if (statusCode == 401 || statusCode == 403 || statusCode == 500 || statusCode == 503) {
                FileLogger.d(TAG, "状态码 " + statusCode + " 表示接入点不可用，触发切换");
                isAccessPointUnavailable = true;
              }
              else if (statusCode == 400) {
                String errorBody = responseException.getCustomMessage();
                if (ContextLengthUtils.isContextLengthError(errorBody)) {
                  handleContextLengthError(errorBody, true, requestUsageTurnId);
                  return;
                }
              }
            }

            String errorBody = responseException.getCustomMessage();
            FileLogger.e(TAG, "HTTP " + (response != null ? response.code() : 0) + ": " + errorBody);

            if (isHtmlResponse(errorBody))
            {
              FileLogger.e(TAG, "API 返回 HTML 页面，防止崩溃");
              runOnUiThread(() ->
              {
                messageAdapter.addMessage(new MessageItem("API 返回 HTML 页面", MessageType.AI));
                scrollToBottom();
                finishUsageTurnWithoutFinalMessage(requestUsageTurnId);
              });
              return;
            }
          }
          else
          {
            FileLogger.e(TAG, "未知异常，不触发切换：" + error.getMessage());
          }

          if (isAccessPointUnavailable)
          {
            int failures = modelAccessPointManager.reportCurrentAccessPointUnavailable();
            FileLogger.w(TAG, "🔥 [FAILURE_COUNT] 接入点不可用，计数器递增：" + failures);

            sendChatRequestTongYi(requestUsageTurnId);
          }
          else
          {
            modelAccessPointManager.resetFailureCount();
            runOnUiThread(() -> finishUsageTurnWithoutFinalMessage(requestUsageTurnId));
          }
          });
        }
      },
      () ->
      {
      },
      currentReservedMessageId);
    }
    else
    {
      runOnUiThread(() -> finishUsageTurnWithoutFinalMessage(requestUsageTurnId));
    }
  }

  private void handleRateLimitError(long usageTurnId)
  {
    if (rateLimitRetryCount >= MAX_RATE_LIMIT_RETRIES)
    {
      FileLogger.e(TAG, "❌ [RATE_LIMIT] 限流重试次数过多（" + rateLimitRetryCount + " >= " + MAX_RATE_LIMIT_RETRIES + "），切换接入点");
      rateLimitRetryCount = 0;

      int failures = modelAccessPointManager.reportCurrentAccessPointUnavailable();
      FileLogger.w(TAG, "🔥 [FAILURE_COUNT] 限流导致接入点标记为不可用，计数器：" + failures);

      sendChatRequestTongYi(usageTurnId);
      return;
    }

    int delayMs = 1000 * (1 << rateLimitRetryCount);

    new Handler(Looper.getMainLooper()).postDelayed(() ->
    {
      if (usageTurnId != activeUsageTurnId || turnContexts.get(usageTurnId) != contextManager) return;
      rateLimitRetryCount++;
      sendChatRequestTongYi(usageTurnId);
    }, delayMs);
  }

  private boolean isHtmlResponse(String content)
  {
    if (content == null || content.isEmpty())
    {
      return false;
    }

    String trimmedContent = content.trim();
    return trimmedContent.startsWith("<!DOCTYPE html") ||
           trimmedContent.startsWith("<html") ||
           trimmedContent.startsWith("<HTML") ||
           trimmedContent.contains("<title") ||
           trimmedContent.contains("<TITLE");
  }

  protected void parseTongYiResponse(String jsonString)
  {
    parseTongYiResponse(jsonString, null, activeUsageTurnId, accumulatedAnswer, new RequestState(contextManager, toolManager, sessionGeneration));
  }

  private void parseTongYiResponse(String jsonString, String responseMessageId,
                                   long responseUsageTurnId,
                                   StringBuilder responseAccumulator, RequestState requestState)
  {
    final ContextManager contextManager = requestState.context;
    final ToolManager toolManager = requestState.tools;
    try
    {
      TongYiResponse response = new Gson().fromJson(jsonString, TongYiResponse.class);

      if (response != null && response.getError() != null)
      {
        String errorMessage = response.getError().getMessage();
        if (contextManager != SisterFutureActivity.this.contextManager || requestState.generation != sessionGeneration) {
          contextManager.addAssistantMessage(errorMessage, responseMessageId, null);
          contextManager.discardReservedMessageId(responseMessageId);
          finishUsageTurnWithoutFinalMessage(responseUsageTurnId);
          return;
        }
        boolean isContextTooLong = ContextLengthUtils.isContextLengthError(errorMessage);

        if (isContextTooLong)
        {
          handleContextLengthError(errorMessage, true, responseUsageTurnId);
        }
        else
        {
          runOnUiThread(() ->
          {
            MessageItem errorItem = responseMessageId != null && !responseMessageId.isEmpty()
              ? MessageItem.withMessageId(errorMessage, MessageType.AI, responseMessageId)
              : new MessageItem(errorMessage, MessageType.AI);
            finalAssistantMessageIds.put(responseUsageTurnId, errorItem.getMessageId());
            messageAdapter.addMessage(errorItem);
            scrollToBottom();
            ttsSayReply(errorMessage);
            contextManager.addAssistantMessage(errorMessage, errorItem.getMessageId(), null);
            attachTurnUsageToFinalMessage(responseUsageTurnId);
          });
        }
        return;
      }

      if (response == null || response.getChoices() == null || response.getChoices().isEmpty())
      {
        FileLogger.e(TAG, "响应为空或 choices 为空");
        return;
      }

      Choice choice = response.getChoices().get(0);
      Delta delta = choice.getDelta();

      if (delta != null && delta.getToolCalls() != null && !delta.getToolCalls().isEmpty())
      {
        accumulateToolCalls(delta.getToolCalls(), requestState.originalIds, requestState.arguments);
      }

      if (contextManager != SisterFutureActivity.this.contextManager || requestState.generation != sessionGeneration) {
        if (delta != null && delta.getContent() != null) responseAccumulator.append(delta.getContent());
        String finish = choice.getFinishReason();
        if ("tool_calls".equals(finish)) {
          // Do not start new side effects after a UI reset. Preserve the calls with cancellation results.
          JSONArray cancelled = new JSONArray();
          for (ToolCall call : getFinalToolCalls(requestState.originalIds, requestState.arguments)) {
            cancelled.put(new JSONObject().put("id", call.getId()).put("type", "function")
              .put("function", new JSONObject().put("name", call.getFunction().getName())
                .put("arguments", call.getFunction().getArguments())));
          }
          JSONObject message = new JSONObject().put("role", "assistant")
            .put("content", responseAccumulator.toString()).put("tool_calls", cancelled);
          if (responseMessageId != null) message.put("id", responseMessageId);
          contextManager.addRawMessage(message);
          for (int i = 0; i < cancelled.length(); i++) {
            JSONObject call = cancelled.getJSONObject(i);
            contextManager.addToolMessage(call.getString("id"), call.getJSONObject("function").getString("name"),
              "{\"status\":\"cancelled\",\"message\":\"会话已切换，此工具未执行\"}");
          }
        } else if (finish != null && !finish.isEmpty()) {
          contextManager.addAssistantMessage(responseAccumulator.toString(), responseMessageId, null);
        }
        if (finish != null && !finish.isEmpty()) {
          contextManager.discardReservedMessageId(responseMessageId);
          finishUsageTurnWithoutFinalMessage(responseUsageTurnId);
        }
        return;
      }

      if ("tool_calls".equals(choice.getFinishReason()))
      {
        if (delta != null && delta.getContent() != null && !delta.getContent().isEmpty())
        {
          responseAccumulator.append(delta.getContent());
        }
        final String toolCallPreamble = responseAccumulator.toString();
        logToolHopDiagnostic("model_tool_finish_before_increment", responseUsageTurnId,
          responseMessageId, "preambleChars=" + toolCallPreamble.length());
        toolCallHopCount++;
        logToolHopDiagnostic("model_tool_finish_after_increment", responseUsageTurnId,
          responseMessageId, "");
        FileLogger.i(TAG, "🔗 [TOOL_HOP] 当前工具调用跳数：" + toolCallHopCount
          + " / " + getMaxToolCallHops());

        runOnUiThread(() ->
        {
          try
          {
            List<ToolCall> finalCalls = getFinalToolCalls(requestState.originalIds, requestState.arguments);

            if (finalCalls == null || finalCalls.isEmpty())
            {
              FileLogger.w(TAG, "没有有效的工具调用，跳过执行");
              return;
            }

            JSONObject assistantMessage = new JSONObject();
            assistantMessage.put("role", "assistant");
            if (!toolCallPreamble.trim().isEmpty())
            {
              assistantMessage.put("content", toolCallPreamble);
            }
            if (responseMessageId != null && !responseMessageId.isEmpty())
            {
              assistantMessage.put("id", responseMessageId);
            }

            JSONArray toolCallsArray = new JSONArray();
            java.util.Map<String, JSONObject> pendingResults = new java.util.concurrent.ConcurrentHashMap<>();
            com.stupidbeauty.sisterfuture.tool.ToolBatchCompletion batch = new com.stupidbeauty.sisterfuture.tool.ToolBatchCompletion();
            java.util.Set<String> registeredCallIds = new java.util.HashSet<>();

            for (ToolCall call : finalCalls)
            {
              if (call == null || call.getFunction() == null) continue;

              String toolName = call.getFunction().getName();
              String argsJsonStr = call.getFunction().getArguments();
              String toolCallId = call.getId();

              if (toolName == null || toolCallId == null)
              {
                FileLogger.w(TAG, "工具调用无效：name 或 id 为空");
                continue;
              }
              if (!registeredCallIds.add(toolCallId)) continue;

              if (argsJsonStr == null || argsJsonStr.trim().isEmpty())
              {
                argsJsonStr = "{}";
              }

              JSONObject args;
              try
              {
                args = new JSONObject(argsJsonStr);
              }
              catch (JSONException e)
              {
                args = ToolArgumentsParser.parseOrEmpty(argsJsonStr);
                if (args.length() > 0)
                {
                  FileLogger.w(TAG, "⚠️ [TOOL_CALL_JSON_RECOVERED] 工具调用参数 JSON 格式错误，已恢复 | toolName=" + toolName + ", toolCallId=" + toolCallId + ", keyCount=" + args.length());
                }
                else
                {
                  FileLogger.w(TAG, "⚠️ [TOOL_CALL_JSON_EMPTY] 工具调用参数 JSON 无法恢复，将交由工具报告缺少参数 | toolName=" + toolName + ", toolCallId=" + toolCallId);
                }
              }

              // 历史消息只保存规范 JSON，避免下一轮再次被无效参数污染。
              argsJsonStr = args.toString();

              JSONObject toolCallObject = new JSONObject();
              toolCallObject.put("id", toolCallId);
              toolCallObject.put("type", "function");

              JSONObject functionObject = new JSONObject();
              functionObject.put("name", toolName);
              functionObject.put("arguments", argsJsonStr);
              toolCallObject.put("function", functionObject);
              toolCallsArray.put(toolCallObject);

              if (toolManager.isToolAsync(toolName))
              {
                SisterFutureService.updateNotificationStatus(SisterFutureActivity.this, "正在执行：" + toolName);

                FileLogger.d(TAG, "🔧 [TOOL_EXEC_START] 执行异步工具 | id=" + toolCallId + " | name=" + toolName);

                toolManager.executeToolAsync(toolCallId, toolName, args, new Tool.OnResultCallback()
                {
                  @Override
                  public void onResult(JSONObject result)
                  {
                    FileLogger.d(TAG, "🔧 [TOOL_ASYNC_RESULT] 异步工具成功 | id=" + toolCallId + " | name=" + toolName);

                    synchronized (pendingResults)
                    {
                      try
                      {
                        JSONObject wrapper = new JSONObject();
                        wrapper.put("id", toolCallId);
                        wrapper.put("name", toolName);
                        wrapper.put("result", result);
                        wrapper.put("continueAfterResult", shouldContinueToolResult(toolManager, toolName, result));
                        pendingResults.putIfAbsent(toolCallId, wrapper);
                        FileLogger.d(TAG, "🔧 [TOOL_PENDING_UPDATE] pendingResults 大小：" + pendingResults.size() + " / total=" + toolCallsArray.length());
                      }
                      catch (Exception e)
                      {
                        FileLogger.e(TAG, "封装异步结果失败", e);
                      }

                      if (batch.claim(pendingResults.size(), toolCallsArray.length()))
                      {
                        FileLogger.d(TAG, "🔧 [TOOL_ALL_COMPLETE] 所有工具完成，准备调用 postProcessToolResults");
                        postProcessToolResults(pendingResults, assistantMessage, toolCallsArray,
                          responseUsageTurnId, contextManager, toolManager, requestState.generation);
                      }
                    }
                  }

                  @Override
                  public void onError(Exception e)
                  {
                    FileLogger.e(TAG, "❌ [TOOL_ASYNC_ERROR] 异步工具失败 | id=" + toolCallId + " | name=" + toolName + " | error=" + e.getMessage());

                    synchronized (pendingResults)
                    {
                      try
                      {
                        JSONObject errorResult = new JSONObject();
                        errorResult.put("error", e.getMessage());
                        errorResult.put("error_type", e.getClass().getSimpleName());
                        errorResult.put("tool_name", toolName);

                        JSONObject wrapper = new JSONObject();
                        wrapper.put("id", toolCallId);
                        wrapper.put("name", toolName);
                        wrapper.put("result", errorResult);
                        wrapper.put("continueAfterResult", shouldContinueToolResult(toolManager, toolName, errorResult));
                        pendingResults.putIfAbsent(toolCallId, wrapper);

                        FileLogger.d(TAG, "🔧 [TOOL_ERROR_HANDLER] 错误处理器触发 | pendingResultsSize=" + pendingResults.size() + " | toolCallsCount=" + toolCallsArray.length());

                        if (batch.claim(pendingResults.size(), toolCallsArray.length()))
                        {
                          FileLogger.d(TAG, "🔧 [TOOL_ALL_COMPLETE] 所有工具完成（含错误），准备调用 postProcessToolResults");
                          postProcessToolResults(pendingResults, assistantMessage, toolCallsArray,
                            responseUsageTurnId, contextManager, toolManager, requestState.generation);
                        }
                      }
                      catch (Exception ex)
                      {
                        FileLogger.e(TAG, "❌ [TOOL_ERROR_WRAPPER_FAIL] 封装错误结果失败", ex);
                      }
                    }
                  }
                });
              }
              else
              {
                FileLogger.d(TAG, "🔧 [TOOL_SYNC_EXEC] 执行同步工具 | id=" + toolCallId + " | name=" + toolName);

                JSONObject toolResult = new JSONObject();

                try
                {
                  toolResult = toolManager.executeTool(toolName, args);
                  FileLogger.d(TAG, "🔧 [TOOL_SYNC_SUCCESS] 同步工具成功 | id=" + toolCallId + " | name=" + toolName);
                  FileLogger.d(TAG, "🔧 [TOOL_RESULT] toolResult: " + (toolResult != null ? toolResult.toString() : "null"));
                }
                catch (IllegalArgumentException e)
                {
                  FileLogger.e(TAG, "❌ [TOOL_SYNC_ILLEGAL_ARG] 同步工具参数错误 | id=" + toolCallId + " | name=" + toolName, e);
                  JSONObject errorResult = new JSONObject();
                  errorResult.put("error", e.getMessage());
                  errorResult.put("tool_name", toolName);
                  errorResult.put("request", args.toString());
                  toolResult = errorResult;
                }
                catch (Exception e)
                {
                  FileLogger.e(TAG, "❌ [TOOL_SYNC_ERROR] 同步工具执行出错 | id=" + toolCallId + " | name=" + toolName, e);
                  JSONObject errorResult = new JSONObject();
                  errorResult.put("error", "工具执行出错：" + e.getMessage());
                  errorResult.put("tool_name", toolName);
                  errorResult.put("request", args.toString());
                  errorResult.put("stack_trace", android.util.Log.getStackTraceString(e));
                  toolResult = errorResult;
                }

                JSONObject wrapper = new JSONObject();
                wrapper.put("id", toolCallId);
                wrapper.put("name", toolName);
                wrapper.put("result", toolResult);
                wrapper.put("continueAfterResult", shouldContinueToolResult(toolManager, toolName, toolResult));
                pendingResults.putIfAbsent(toolCallId, wrapper);
              }
            }

            assistantMessage.put("tool_calls", toolCallsArray);
            contextManager.addRawMessage(assistantMessage);
            contextManager.discardReservedMessageId(responseMessageId);
            contextManager.increaseMaxRounds();
            batch.finishRegistration();

            runOnUiThread(() ->
            {
              if (contextManager != SisterFutureActivity.this.contextManager || requestState.generation != sessionGeneration) return;
              StringBuilder callText = new StringBuilder();
              if (!toolCallPreamble.trim().isEmpty())
              {
                callText.append(toolCallPreamble).append("\n\n");
              }
              callText.append("🛠️ 正在调用工具：\n");
              for (ToolCall call : finalCalls)
              {
                if (call != null && call.getFunction() != null)
                {
                  String toolName = call.getFunction().getName();
                  callText.append("- `").append(toolName).append("`").append("\n");
                }
              }

              if (responseMessageId != null && !responseMessageId.isEmpty()
                && messageAdapter.getMessagePositionById(responseMessageId) >= 0)
              {
                messageAdapter.updateAiMessageById(responseMessageId, callText.toString());
              }
              else
              {
                MessageItem toolCallItem = responseMessageId != null && !responseMessageId.isEmpty()
                  ? MessageItem.withMessageId(callText.toString(), MessageType.AI, responseMessageId)
                  : new MessageItem(callText.toString(), MessageType.AI);
                messageAdapter.addMessage(toolCallItem);
              }
              scrollToBottom();
            });

            if (batch.claim(pendingResults.size(), toolCallsArray.length()))
            {
              FileLogger.d(TAG, "🔧 [TOOL_SYNC_ALL_COMPLETE] 同步工具全部完成，准备调用 postProcessToolResults");
              postProcessToolResults(pendingResults, assistantMessage, toolCallsArray,
                responseUsageTurnId, contextManager, toolManager, requestState.generation);
            }
          }
          catch (Exception e)
          {
            FileLogger.e(TAG, "处理工具调用失败", e);
          }
        });
        return;
      }

      String answerIncrement = (delta != null && delta.getContent() != null) ? delta.getContent() : "";
      boolean isNewMessage = (responseAccumulator.length() == 0 && !answerIncrement.isEmpty());
      responseAccumulator.append(answerIncrement);

      // 🔍 任务 #958696185511 子任务 #958698459506（1/4 测量）：
      // 首次收到文本增量时开启一次观测会话，流式结束时输出统计摘要。
      // 纯观测，不改变任何渲染行为。
      if (isNewMessage)
      {
        MarkdownRenderDiagnostics.beginStream();
      }

      if (!answerIncrement.isEmpty() && isNewMessage)
      {
        String currentAnswer = responseAccumulator.toString();
        runOnUiThread(() ->
        {
          MessageItem item = responseMessageId != null && !responseMessageId.isEmpty()
            ? MessageItem.withMessageId(currentAnswer, MessageType.AI, responseMessageId)
            : new MessageItem(currentAnswer, MessageType.AI);
          messageAdapter.addMessage(item);
        });
      }
      else if (!answerIncrement.isEmpty())
      {
        String currentAnswer = responseAccumulator.toString();
        runOnUiThread(() ->
        {
          if (responseMessageId != null && !responseMessageId.isEmpty())
          {
            messageAdapter.updateAiMessageById(responseMessageId, currentAnswer);
          }
          else
          {
            messageAdapter.updateAiMessage(messageAdapter.getItemCount() - 1, currentAnswer);
          }
          scrollToBottom();
        });
      }

      String finishReason = choice.getFinishReason();
      if (finishReason != null && !finishReason.isEmpty()
        && !"tool_calls".equals(finishReason))
      {
        runOnUiThread(() ->
        {
          String fullAnswer = responseAccumulator.toString();
          logToolHopDiagnostic("model_text_finish", responseUsageTurnId, responseMessageId,
            "textChars=" + fullAnswer.length()
            + " lengthLimited=" + "length".equals(finishReason)
            + " mentionsHopLimit=" + (fullAnswer.contains("连续")
              && (fullAnswer.contains("安全上限") || fullAnswer.contains("跳"))));

          if ("length".equals(finishReason))
          {
            fullAnswer += "\n\n⚠️ 回复因长度限制被截断";
            if (responseMessageId != null && !responseMessageId.isEmpty())
            {
              messageAdapter.updateAiMessageById(responseMessageId, fullAnswer);
            }
          }

          boolean hasToolCalls = (delta != null && delta.getToolCalls() != null && !delta.getToolCalls().isEmpty());

          if (EmptyDeltaDetectionManager.getInstance().checkAndRecordResponse(fullAnswer, hasToolCalls, contextManager.getHistory().size())) {
              EmptyDeltaDetectionManager.getInstance().acknowledgeTrigger();
              handleContextLengthError("检测到连续空响应，判定为上下文超长", true,
                responseUsageTurnId);
              return;
          }

          if (!hasToolCalls && repeatDetectionManager != null && repeatDetectionManager.recordAndCheck(fullAnswer))
          {
            FileLogger.e(TAG, "🚨 [REPEAT_THRESHOLD_REACHED] 检测到连续 3 次相同回复，触发接入点切换！");

            int failures = modelAccessPointManager.reportCurrentAccessPointUnavailable();
            FileLogger.w(TAG, "🔥 [FAILURE_COUNT] 重复回复导致接入点标记为不可用，计数器：" + failures);

            repeatDetectionManager.reset();

            sendChatRequestTongYi(responseUsageTurnId);
            return;
          }

          ttsSayReply(fullAnswer);
          ModelUsage modelUsage = turnUsageTracker.hasOutstandingRequests(responseUsageTurnId)
            ? null
            : turnUsageTracker.snapshot(responseUsageTurnId);
          if (responseMessageId != null && !responseMessageId.isEmpty())
          {
            finalAssistantMessageIds.put(responseUsageTurnId, responseMessageId);
            contextManager.addAssistantMessage(fullAnswer, responseMessageId, modelUsage);
            messageAdapter.updateAiUsageByMessageId(responseMessageId, modelUsage);
            attachTurnUsageToFinalMessage(responseUsageTurnId);
          }
          else
          {
            contextManager.addAssistantMessage(fullAnswer);
          }
          contextManager.increaseMaxRounds();

          SisterFutureService.updateNotificationStatus(SisterFutureActivity.this, "回复完成");

          modelAccessPointManager.resetFailureCount();
          rateLimitRetryCount = 0;
          resetToolCallHopGuard("model_reply_complete", responseUsageTurnId);
          // 🔍 任务 #958696185511 子任务 #958698459506（1/4 测量）：
          // 流式结束，输出本次会话的渲染闪烁统计。
          MarkdownRenderDiagnostics.finishStream();
          // 🔍 任务 #958696185511 子任务 #958698646241（2/4 方案A）：
          // 流式结束，立即刷新确保最终内容完整显示。
          messageAdapter.flushStreamingUpdate();
        });
      }
    }
    catch (Exception e)
    {
      FileLogger.e(TAG, "解析 JSON 响应失败：" + e.getMessage());
    }
  }

  private void postProcessToolResults(java.util.Map<String, JSONObject> pendingResults,
                                    JSONObject assistantMessage,
                                    JSONArray toolCallsArray,
                                    long usageTurnId, ContextManager contextManager, ToolManager toolManager, long generation)
  {
    FileLogger.d(TAG, "🔧 [POST_PROCESS_ENTER] 进入 postProcessToolResults | pendingResultsSize=" + pendingResults.size() + " | toolCallsCount=" + toolCallsArray.length());

    // 🆕 #895164334399 v5: 在工具结果落库之前，先把 assistant 消息加入 history。
    // 这样 tool 消息进入 history 时，对应的 assistant+tool_calls 一定已经在前面，
    // normalize 算法能正确配对，避免"快速返回的工具 callback 抢先 addToolMessage"导致的 NORM_NO_MATCH 误丢弃。
    if (assistantMessage != null && !assistantMessage.has("tool_calls")) {
      try {
        assistantMessage.put("tool_calls", toolCallsArray);
        contextManager.addRawMessage(assistantMessage);
        FileLogger.i(TAG, "🩹 [V5_ASSISTANT_FIRST] assistant 消息先入 history（在 postProcessToolResults 入口）");
      } catch (JSONException v5e) {
        FileLogger.e(TAG, "❌ [V5_ASSISTANT_FIRST] 写入失败", v5e);
      }
    }
    runOnUiThread(() ->
    {
      try
      {
        boolean hopHasError = false;
        boolean continueAfterResults = true;
        JSONArray failedTools = new JSONArray();

        for (int i = 0; i < toolCallsArray.length(); i++)
        {
          JSONObject call = toolCallsArray.getJSONObject(i);
          String id = call.getString("id");
          JSONObject wrapper = pendingResults.get(id);

          if (wrapper == null)
          {
            FileLogger.w(TAG, "⚠️ [SKIP] 工具结果不存在 | id=" + id);
            continue;
          }

          String name = wrapper.getString("name");
          JSONObject result = wrapper.getJSONObject("result");
          
          // #960877934622 通用截断器：防止超大工具返回体撑爆上下文
          // 在 parseAttachments 之前截断，确保 attachments 不丢失
          result = ToolResultLimiter.limit(result, name);
          
          continueAfterResults &= wrapper.optBoolean("continueAfterResult", true);

          if (isToolErrorResult(result))
          {
            hopHasError = true;
            failedTools.put(name);
          }

          boolean isDuplicate = !toolManager.tryMarkToolCallAsReplied(id);

          if (isDuplicate)
          {
            FileLogger.w(TAG, "⚠️ [DUPLICATE] 发现重复工具 | id=" + id + " | name=" + name + " | 说明已处理过，跳过本次请求触发");
            continue;
          }

          FileLogger.d(TAG, "🔧 [PROCESS] 处理工具消息 | id=" + id + " | name=" + name);
          contextManager.addToolMessage(id, name, result.toString());
          FileLogger.d(TAG, "工具消息已添加：ID=" + id + ", Name=" + name);

          // 🔥 新增：解析 attachments 字段（如果存在）
          List<Attachment> attachments = parseAttachments(result);

          MessageItem messageItem = new MessageItem(
            "🛠️ 工具调用结果：" + name + "\n" + result.toString(),
            MessageType.TOOL_CALL_RESULT
          );

          if (attachments != null && !attachments.isEmpty())
          {
            messageItem.setAttachments(attachments);
            FileLogger.i(TAG, "🔥 [ATTACHMENT] 工具结果包含 " + attachments.size() + " 个附件 | toolName=" + name);
          }

          if (contextManager == SisterFutureActivity.this.contextManager) messageAdapter.addMessage(messageItem);
        }

        if (!continueAfterResults || contextManager != SisterFutureActivity.this.contextManager || generation != sessionGeneration) {
          finishUsageTurnWithoutFinalMessage(usageTurnId);
          return;
        }
        clearAccumulatedToolCalls();

        consecutiveToolErrorHops = hopHasError ? consecutiveToolErrorHops + 1 : 0;
        logToolHopDiagnostic("tool_results_guard_check", usageTurnId,
          assistantMessage.optString("id", ""),
          "callCount=" + toolCallsArray.length() + " hasError=" + hopHasError);
        FileLogger.i(TAG, "🔗 [TOOL_HOP_RESULT] hop=" + toolCallHopCount
          + ", hasError=" + hopHasError
          + ", consecutiveErrorHops=" + consecutiveToolErrorHops);

        if (toolCallHopCount >= getMaxToolCallHops()
          || consecutiveToolErrorHops >= MAX_CONSECUTIVE_TOOL_ERROR_HOPS)
        {
          stopToolCallChainAndAskOwner(hopHasError, failedTools, usageTurnId);
          return;
        }

        FileLogger.i(TAG, "🚀 [TRIGGER] 准备触发新请求 | toolCallsCount=" + toolCallsArray.length());
        sendChatRequestTongYi(usageTurnId);
      }
      catch (Exception e)
      {
        FileLogger.e(TAG, "postProcessToolResults 出错", e);
      }
    });
  }

  private boolean shouldContinueToolResult(ToolManager manager, String name, JSONObject result)
  {
    Tool tool = manager.getTool(name);
    return tool == null || tool.shouldContinueAfterResult(result);
  }

  private boolean isToolErrorResult(JSONObject result)
  {
    if (result == null || result.has("error")) return true;

    String status = result.optString("status", "").trim().toLowerCase(java.util.Locale.US);
    if ("error".equals(status) || "failed".equals(status) || "failure".equals(status)) return true;

    return result.has("success") && !result.optBoolean("success", true);
  }

  private void stopToolCallChainAndAskOwner(boolean stoppedForErrors, JSONArray failedTools,
                                            long usageTurnId)
  {
    String message;
    if (consecutiveToolErrorHops >= MAX_CONSECUTIVE_TOOL_ERROR_HOPS)
    {
      message = "主人，工具已经连续 " + consecutiveToolErrorHops
        + " 跳执行出错，我先停止自动重试，避免无止境循环。"
        + (failedTools.length() > 0 ? "最近出错的工具：" + failedTools.toString() + "。" : "")
        + "请告诉我是修改参数、换一种工具，还是停止这个任务？";
    }
    else
    {
      message = "主人，这轮任务已经连续调用工具 " + toolCallHopCount
        + " 跳，达到安全上限，我先停下来。"
        + (stoppedForErrors ? "最后一跳包含工具错误。" : "")
        + "请告诉我要继续、调整方案，还是停止这个任务？";
    }

    message = com.stupidbeauty.sisterfuture.utils.ToolHopPolicy.markClientNotice(message);
    FileLogger.w(TAG, "🛑 [TOOL_HOP_LIMIT] " + message);
    MessageItem messageItem = new MessageItem(message, MessageType.AI);
    logToolHopDiagnostic("app_generated_limit_message", usageTurnId,
      messageItem.getMessageId(), "errorLimit="
        + (consecutiveToolErrorHops >= MAX_CONSECUTIVE_TOOL_ERROR_HOPS));
    ModelUsage modelUsage = turnUsageTracker.hasOutstandingRequests(usageTurnId)
      ? null
      : turnUsageTracker.snapshot(usageTurnId);
    finalAssistantMessageIds.put(usageTurnId, messageItem.getMessageId());
    messageItem.setModelUsage(modelUsage);
    contextManager.addAssistantMessage(message, messageItem.getMessageId(), modelUsage);
    messageAdapter.addMessage(messageItem);
    attachTurnUsageToFinalMessage(usageTurnId);
    SisterFutureService.updateNotificationStatus(this, "等待主人指示");
    scrollToBottom();
    ttsSayReply(message);
  }

  // Metadata only: never include prompts, tool arguments/results, or credentials.
  private void logToolHopDiagnostic(String event, long sourceTurnId, String messageId,
                                    String details)
  {
    FileLogger.i(TAG, "[TOOL_HOP_DIAG] event=" + event
      + " activity=" + Integer.toHexString(System.identityHashCode(this))
      + " sourceTurn=" + sourceTurnId + " activeTurn=" + activeUsageTurnId
      + " staleTurn=" + (sourceTurnId != activeUsageTurnId)
      + " messageId=" + (messageId == null ? "none" : messageId)
      + " hop=" + toolCallHopCount + " errorHops=" + consecutiveToolErrorHops
      + " mainThread=" + (Looper.myLooper() == Looper.getMainLooper())
      + " " + details);
  }

  private void resetToolCallHopGuard(String reason, long sourceTurnId)
  {
    logToolHopDiagnostic("reset_before", sourceTurnId, null, "reason=" + reason);
    toolCallHopCount = 0;
    consecutiveToolErrorHops = 0;
    logToolHopDiagnostic("reset_after", sourceTurnId, null, "reason=" + reason);
  }

  private void startNewUsageTurn()
  {
    logToolHopDiagnostic("new_turn_before", activeUsageTurnId, null, "");
    activeUsageTurnId = turnUsageTracker.startTurn();
    logToolHopDiagnostic("new_turn_after", activeUsageTurnId, null, "");
    FileLogger.d(TAG, "📊 [MODEL_USAGE] 开始用户轮次 | turnId=" + activeUsageTurnId);
  }

  private void attachTurnUsageToFinalMessage(long turnId)
  {
    if (turnUsageTracker.hasOutstandingRequests(turnId)) return;

    String messageId = finalAssistantMessageIds.get(turnId);
    ModelUsage modelUsage = turnUsageTracker.snapshot(turnId);
    if (messageId == null) return;

    if (modelUsage != null)
    {
      ContextManager owner = turnContexts.get(turnId);
      if (owner == null) return;
      owner.updateAssistantMessageUsage(messageId, modelUsage);
      if (owner == contextManager) messageAdapter.updateAiUsageByMessageId(messageId, modelUsage);
    }
    finalAssistantMessageIds.remove(turnId);
    turnUsageTracker.finishTurn(turnId);
    turnContexts.remove(turnId);
    if (activeUsageTurnId == turnId) activeUsageTurnId = 0L;
  }

  private void finishUsageTurnWithoutFinalMessage(long turnId)
  {
    if (turnUsageTracker.hasOutstandingRequests(turnId)) return;
    if (finalAssistantMessageIds.containsKey(turnId))
    {
      attachTurnUsageToFinalMessage(turnId);
      return;
    }

    turnUsageTracker.finishTurn(turnId);
    turnContexts.remove(turnId);
    if (activeUsageTurnId == turnId) activeUsageTurnId = 0L;
  }

  private void scrollToBottom()
  {
    if (messageAdapter.getItemCount() > 0)
    {
      articleListmyRecyclerView.post(() -> {
        articleListmyRecyclerView.scrollToPosition(messageAdapter.getItemCount() - 1);
      });
    }
  }

  @Override
  public void onBackPressed()
  {
    if (null!=mTts)
    {
      mTts.shutdown();
    }

    super.onBackPressed();
  }

  private void ttsSayReply(final String text)
  {
    ttsByFindroidTts(text);
  }

  private void ttsByFindroidTts(String text)
  {
    ThreadPoolManager.getInstance().execute(() ->
    {
      float speed = 1.0F;

      String inputText = text;
      if (TextUtils.isEmpty(inputText))
      {
        inputText = DEFAULT_INPUT_TEXT;
      }
      TtsManager.getInstance().speak(inputText, speed, true);
    });
  }

  private final RecognizerListener mRecognizerListener=new RecognizerListener()
	{
		@Override
		public void onVolumeChanged(int i, byte[] bytes)
    {
      volumeIndicatorprogressBar.setProgress(i);
		}

		@Override
		public void onBeginOfSpeech()
    {
      voiceRecognizeResultString="";
      volumeIndicatorprogressBar.setVisibility(View.VISIBLE);
		}

		@Override
		public void onEndOfSpeech()
    {
      volumeIndicatorprogressBar.setVisibility(View.INVISIBLE);
      voiceEndDetected=true;
		}

		@Override
		public void onResult(RecognizerResult recognizerResult, boolean b)
    {
      progressBar.setVisibility(View.INVISIBLE);
      commandRecognizebutton2.setVisibility(View.VISIBLE);
      commandRecognizebutton2.setEnabled(true);
      String text=recognizerResult.getResultString();

      Gson gson=new Gson();
      VoiceRecognizeResult voiceRecognizeResult=gson.fromJson(text, VoiceRecognizeResult.class);
      String saidText=voiceRecognizeResult.getSaidText();

      recognizeResulttextView.append(saidText);
      voiceRecognizeResultString=voiceRecognizeResultString+saidText;

      boolean isLast=voiceRecognizeResult.isLs();

      if (isLast)
      {
        sendMessageToSister(voiceRecognizeResultString);
        recognizeResulttextView.setText("");
      }
    }

    @Override
		public void onError(SpeechError speechError)
		{
      commandRecognizebutton2.setVisibility(View.VISIBLE);
      commandRecognizebutton2.setEnabled(true);
      progressBar.setVisibility(View.INVISIBLE);
      String errorText=speechError.getErrorDescription();

      recognizeResulttextView.setText(errorText+",error code:"+speechError.getErrorCode());
		}

		@Override
		public void onEvent(int i, int i1, int arg2, Bundle bundle)
    {
    }
	};

  private final View.OnTouchListener commandRecognizeButtonTouchListener=new View.OnTouchListener()
  {
    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouch(View v, MotionEvent event)
    {
      switch (event.getAction())
      {
        case MotionEvent.ACTION_DOWN:
          commandRecognizebutton2startRecognize();
          break;

        case MotionEvent.ACTION_UP:
          stopRecordbutton2();
          break;
      }
      return true;
   }
  };

  private void connectSignals()
  {
    commandRecognizebutton2.setOnTouchListener(commandRecognizeButtonTouchListener);
  }

  private void startHttpServer()
  {
    AsyncHttpServer server=new AsyncHttpServer();
    CommitTextCallback commitTextCallback=new CommitTextCallback();
    server.get("/commitText/", commitTextCallback);
    PhoneInformationCallback phoneInformationCallback=new PhoneInformationCallback();
    server.get("/phoneInformation/", phoneInformationCallback);
    server.listen(LanServicePort);
  }

  private static String buildEnhancedSystemPrompt(ToolManager toolManager, Context context)
  {
    SystemPromptManager promptManager = SystemPromptManager.getInstance(context);

    StringBuilder promptBuilder = new StringBuilder();

    promptBuilder.append(promptManager.getCurrentPrompt());
    promptBuilder.append("\n\n");

    List<Tool> tools = toolManager.getRegisteredTools();
    if (!tools.isEmpty())
    {
      promptBuilder.append("你可以使用以下工具来获取实时信息，请在需要时调用，不要自行编造：\n");

      for (Tool tool : tools)
      {
        if (!tool.shouldInclude()) continue;

        String name = tool.getName();
        String description = "（无描述）";

        try
        {
          JSONObject definition = tool.getDefinition();
          if (definition.has("function"))
          {
            JSONObject funcDef = definition.getJSONObject("function");
            if (funcDef.has("description") && !funcDef.isNull("description"))
            {
              description = funcDef.getString("description");
            }
          }
        }
        catch (Exception e)
        {
          FileLogger.e("SisterFutureActivity", "提取工具描述失败：" + name, e);
        }

        promptBuilder.append("- ").append(name).append(":").append(description).append("\n");
      }

      for (Tool tool : tools)
      {
        String enhancement = tool.getSystemPromptEnhancement(context);
        if (enhancement != null && !enhancement.trim().isEmpty())
        {
          promptBuilder.append("\n【").append(tool.getName()).append(" 特别约束】")
                      .append(enhancement).append("\n");
        }
      }

      promptBuilder.append("\n/no_think\n");
    }
    return com.stupidbeauty.sisterfuture.utils.ToolHopPolicy.appendToSystemPrompt(
      promptBuilder.toString());
  }

  @Override
	protected void onCreate(Bundle savedInstanceState)
	{
		super.onCreate(savedInstanceState);
		requestWindowFeature(Window.FEATURE_NO_TITLE);
		setContentView(R.layout.sister_future);

    initServices();
    initData();
    initImagePicker();
    initTools();
    initView();
    connectSignals();
    displayExistingContext();

    scheduleStartBuiltinFtpServer();

    SisterFutureService.startForegroundService(this);

    if (savedInstanceState == null)
    {
      articleListmyRecyclerView.post(() -> {
        scrollToBottom();
      });
    }
	}

  private void initServices()
  {
    TtsManager.getInstance().init(this);
    mTts=new TextToSpeech(this,this);
    registerBroadcastReceiver();
    startHttpServer();
    mediaPlayer = new MediaPlayer();
    mediaPlayer.setAudioStreamType(AudioManager.STREAM_MUSIC);

    permissionManager = new PermissionManager(this, new PermissionManager.PermissionCallback() {
      @Override
      public void onAllPermissionsGranted() {
        FileLogger.d(TAG, "All permissions granted");
      }

      @Override
      public void onPermissionDenied(String permission) {
        FileLogger.w(TAG, "Permission denied: " + permission);
      }

      @Override
      public void onNotificationPermissionDenied() {
        FileLogger.w(TAG, "Notification permission denied");
      }

      @Override
      public void onNotificationPermissionPermanentlyDenied() {
        FileLogger.w(TAG, "Notification permission permanently denied, need to go to settings");
        permissionManager.showPermissionPermanentlyDeniedDialog();
      }
    });

    if (permissionManager != null) {
      permissionManager.checkPermission();
      permissionManager.requestNotificationPermission();
    }
  }

  private void initData()
  {
    sessionManager = new SessionManager(this);
    contextManager = sessionManager.getCurrentContextManager();
    modelAccessPointManager = new ModelAccessPointManager(this);
    memoryManager = new MemoryManager(this);
    repeatDetectionManager = new RepeatDetectionManager();

    // #954151647060 启动时按体积阈值自动触发一次上下文压缩（失败只记日志，不影响启动）
    // #954151647060 启动时自动压缩的调用点已移到 initView() 之后（界面反馈需要 messageAdapter）
  }

  private void initTools()
  {
    toolManager = new ToolManager();

    ToolRegistry.registerAll(
      toolManager,
      contextManager,
      modelAccessPointManager,
      memoryManager,
      this,
      this::startNewSessionFrom
    );
  }

  private void initView()
  {
    ButterKnife.bind(this);
    initializeMsc();
    messageAdapter = new MessageAdapter();
    articleListmyRecyclerView.setLayoutManager(new LinearLayoutManager(this));
    articleListmyRecyclerView.setAdapter(messageAdapter);

    // #821166321034 设置数据源引用（用于刷新）
    messageAdapter.setContextManager(contextManager);

    // #821166321034 设置删除消息监听器 - 正确的MVC架构
    messageAdapter.setOnMessageDeleteListener(new MessageAdapter.OnMessageDeleteListener() {
      @Override
      public void onMessageDeleted(MessageItem message, int position, String messageId) {
        FileLogger.i(TAG, "🗑️ 收到删除消息回调 | position=" + position + " | messageId=" + messageId);

        if (messageId != null && !messageId.isEmpty()) {
          contextManager.removeMessageById(messageId);
          FileLogger.i(TAG, "🗑️ 已从数据源删除 | messageId=" + messageId);
        } else {
          FileLogger.w(TAG, "⚠️ messageId 为空，使用下标删除 | position=" + position);
          contextManager.removeMessage(position);
        }

        messageAdapter.refreshFromDataSource();
        FileLogger.i(TAG, "🗑️ 已刷新Adapter");
      }
    });

    recognizeResulttextView.setOnEditorActionListener(new TextView.OnEditorActionListener()
    {
      @Override
      public boolean onEditorAction(TextView v, int actionId, KeyEvent event)
      {
        if (actionId == EditorInfo.IME_ACTION_SEND)
        {
          voiceRecognizeResultString = recognizeResulttextView.getText().toString();
          sendChatRequest();
          return true;
        }
        return false;
      }
    });

    // #954151647060 启动时按体积阈值自动触发一次上下文压缩
    // 调用点放在 initView() 之后：压缩完成的界面反馈需要 messageAdapter。
    AutoCompressionStartup.run(contextManager, modelAccessPointManager, new ContextCompressionController.Feedback() {
      @Override
      public void onCompressionStarted(String reason) {
        runOnUiThread(() -> {
          if (isFinishing() || isDestroyed() || messageAdapter == null) return;
          messageAdapter.addMessage(new MessageItem("🗜️ " + reason + "，正在压缩上下文…", MessageType.AI));
          scrollToBottom();
          Toast.makeText(SisterFutureActivity.this, reason + "，正在压缩上下文…", Toast.LENGTH_SHORT).show();
        });
      }

      @Override
      public void onCompressionFinished(int coveredMessages, String status) {
        runOnUiThread(() -> {
          if (isFinishing() || isDestroyed() || messageAdapter == null) return;
          // 先刷新（让压缩后的短历史生效），再追加提示，避免提示被刷新清掉。
          messageAdapter.refreshFromDataSource();
          messageAdapter.addMessage(new MessageItem(
            "✅ 上下文压缩完成，已压缩 " + coveredMessages + " 条历史消息"
              + ("partial".equals(status) ? "（部分完成）" : ""), MessageType.AI));
          scrollToBottom();
          Toast.makeText(SisterFutureActivity.this, "上下文压缩完成，已压缩 " + coveredMessages + " 条历史消息", Toast.LENGTH_SHORT).show();
        });
      }

      @Override
      public void onCompressionFailed(String message) {
        runOnUiThread(() -> {
          if (isFinishing() || isDestroyed() || messageAdapter == null) return;
          messageAdapter.addMessage(new MessageItem(
            "⚠️ 上下文压缩失败（" + message + "），原上下文保留", MessageType.AI));
          scrollToBottom();
        });
      }
    });

    tongYiClient = new TongYiClient(this, modelAccessPointManager, toolManager);
    guideManager = new GuideManager(this, modelAccessPointManager, toolManager);

    String question = getIntent().getStringExtra("question");
    if (question != null)
    {
      sendMessageToSister(question);
    }
  }

  @Override
  public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
    super.onRequestPermissionsResult(requestCode, permissions, grantResults);

    if (permissionManager != null) {
      permissionManager.onRequestPermissionsResult(requestCode, permissions, grantResults);
    }
  }

  private void registerBroadcastReceiver()
  {
    IntentFilter filter = new IntentFilter();

    filter.addAction(Constants.Operation.CommitText);
    filter.addAction(Constants.NativeMessage.NOTIFY_CALLBACK_IP);
    filter.addAction(Constants.Operation.HideKeyboard);

    LocalBroadcastManager localBroadcastManager=LocalBroadcastManager.getInstance(this);
    localBroadcastManager.registerReceiver(mBroadcastReceiver, filter);
  }

  private final BroadcastReceiver mBroadcastReceiver = new BroadcastReceiver()
  {
    @Override
    public void onReceive(Context context, Intent intent)
    {
      String action = intent.getAction();

      if (Constants.Operation.CommitText.equals(action))
      {
        Bundle extras=intent.getExtras();
        voiceRecognizeResultString= extras.getString("text");
        recognizeResulttextView.setText(voiceRecognizeResultString);
        sendChatRequest();
        startFriendShutDownAt2100Service();
      }
    }
  };

  protected void startFriendShutDownAt2100Service()
  {
    Intent intent = new Intent();
    intent.setComponent(new ComponentName("com.stupidbeauty.shutdownat2100androidnative", "com.stupidbeauty.shutdownat2100androidnative.TimeCheckService"));
    startService(intent);
  }

  private void initializeMsc()
  {
    SpeechUtility.createUtility(this, SpeechConstant.APPID+"=56e142d3");
    mIat= SpeechRecognizer.createRecognizer(this, null);
  }

  private void startBuiltinFtpServer()
  {
    File rootDir = getFilesDir();
    File parentDir = rootDir.getParentFile();

    builtinFtpServer = new BuiltinFtpServer(this);
    builtinFtpServerErrorListener = new BuiltinFtpServerErrorListener();

    builtinFtpServer.setPort(FTP_SERVER_PORT);
    builtinFtpServer.setAllowActiveMode(false);
    builtinFtpServer.setErrorListener(builtinFtpServerErrorListener);
    builtinFtpServer.start();

    FileLogger.d(TAG, "🚀 [FTP_DEBUG] 内置 FTP 服务器已启动，端口：" + FTP_SERVER_PORT);
  }

  private void scheduleStartBuiltinFtpServer() {
    Timer timerObj = new Timer();
    TimerTask timerTaskObj = new TimerTask() {
      public void run() {
        startBuiltinFtpServer();
      }
    };
    timerObj.schedule(timerTaskObj, 2000);
  }

  private void initImagePicker()
  {
    FileLogger.d(TAG, "📷 [IMAGE_PICKER_INIT] 图片选择器已初始化");
  }

  private void handleSelectedMedia(Intent data)
  {
    Uri uri = data.getData();
    if (uri == null) return;

    String mimeType = getContentResolver().getType(uri);
    if (mimeType != null && mimeType.startsWith("video/"))
    {
      handleSelectedVideo(uri, mimeType);
    }
    else
    {
      handleSelectedImage(data);
    }
  }

  private void handleSelectedVideo(Uri videoUri, String mimeType)
  {
    final int selectionGeneration = mediaSelectionGeneration;
    isVideoProcessing = true;
    sendButtonn2.setEnabled(false);
    new Thread(() -> {
      File target = null;
      try
      {
        OssManager ossManager = new OssManager(this);
        ossManager.validateConfiguration();

        File videoDirectory = new File(getFilesDir(), "message_videos");
        if (!videoDirectory.exists() && !videoDirectory.mkdirs())
        {
          throw new IOException("无法创建视频存储目录");
        }

        String extension = mimeType != null && mimeType.contains("quicktime") ? ".mov" : ".mp4";
        target = new File(videoDirectory, "user_video_" + System.currentTimeMillis() + extension);
        try (InputStream input = getContentResolver().openInputStream(videoUri);
             FileOutputStream output = new FileOutputStream(target))
        {
          if (input == null) throw new IOException("无法读取所选视频");
          byte[] buffer = new byte[8192];
          int count;
          while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
        }

        String objectKey = "sisterfuture/video-messages/" + System.currentTimeMillis() + "_" + target.getName();
        JSONObject uploadResult = ossManager.uploadFile(target, objectKey, false,
          OssManager.DEFAULT_URL_EXPIRY_SECONDS, null);
        long uploadedVideoSize = uploadResult.getLong("size");

        if (selectionGeneration != mediaSelectionGeneration)
        {
          if (!target.delete()) FileLogger.w(TAG, "⚠️ 无法删除已取消的视频文件: " + target.getAbsolutePath());
          isVideoProcessing = false;
          runOnUiThread(() -> sendButtonn2.setEnabled(true));
          return;
        }

        currentImageBase64 = null;
        currentImagePath = null;
        currentVideoPath = target.getAbsolutePath();
        currentVideoMimeType = mimeType != null ? mimeType : "video/mp4";
        currentVideoRemoteUrl = uploadResult.getString("signedUrl");
        currentVideoOssObjectKey = uploadResult.getString("objectKey");
        currentVideoUrlExpiresAt = uploadResult.getLong("expiresAt");
        isVideoProcessing = false;

        runOnUiThread(() -> {
          sendButtonn2.setEnabled(true);
          Toast.makeText(this, "✅ 视频已上传，可以发送", Toast.LENGTH_SHORT).show();
        });
        FileLogger.i(TAG, "✅ [VIDEO_SELECTED] path=" + currentVideoPath
          + " | size=" + uploadedVideoSize + " | ossObjectKey=" + currentVideoOssObjectKey);
      }
      catch (Exception e)
      {
        if (target != null && target.exists() && !target.delete())
        {
          FileLogger.w(TAG, "⚠️ 无法删除上传失败的视频文件: " + target.getAbsolutePath());
        }
        isVideoProcessing = false;
        FileLogger.e(TAG, "❌ [VIDEO_ERROR] 处理视频失败", e);
        runOnUiThread(() -> {
          sendButtonn2.setEnabled(true);
          Toast.makeText(this, "❌ 视频处理失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
        });
      }
    }, "UserVideoProcessor").start();
  }

  private void deletePendingVideo()
  {
    if (currentVideoPath == null || currentVideoPath.isEmpty()) return;
    try
    {
      File videoDirectory = new File(getFilesDir(), "message_videos").getCanonicalFile();
      File pendingVideo = new File(currentVideoPath).getCanonicalFile();
      if (pendingVideo.getParentFile() != null && pendingVideo.getParentFile().equals(videoDirectory)
          && pendingVideo.exists() && !pendingVideo.delete())
      {
        FileLogger.w(TAG, "⚠️ 无法删除未发送视频: " + pendingVideo.getAbsolutePath());
      }
    }
    catch (Exception e)
    {
      FileLogger.w(TAG, "⚠️ 清理未发送视频失败: " + e.getMessage());
    }
  }

  private JSONObject buildLocalVideoAttachment(String path, String mimeType, String ossObjectKey,
                                               long ossUrlExpiresAt) throws JSONException
  {
    File videoFile = new File(path);
    JSONObject metadata = new JSONObject();
    metadata.put("size", videoFile.length());
    metadata.put("mimeType", mimeType != null ? mimeType : "video/mp4");

    JSONObject attachment = new JSONObject();
    attachment.put("type", "video");
    attachment.put("url", Uri.fromFile(videoFile).toString());
    attachment.put("ossObjectKey", ossObjectKey);
    attachment.put("ossUrlExpiresAt", ossUrlExpiresAt);
    attachment.put("metadata", metadata);
    return attachment;
  }

  private void handleSelectedImage(Intent data)
  {
    try
    {
      Uri imageUri = data.getData();
      if (imageUri == null) return;

      InputStream inputStream = getContentResolver().openInputStream(imageUri);
      if (inputStream == null) return;

      ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
      byte[] buffer = new byte[4096];
      int bytesRead;
      while ((bytesRead = inputStream.read(buffer)) != -1)
      {
        byteArrayOutputStream.write(buffer, 0, bytesRead);
      }
      inputStream.close();

      byte[] imageBytes = byteArrayOutputStream.toByteArray();
      currentImageBase64 = Base64.encodeToString(imageBytes, Base64.NO_WRAP);

      // 🔥 新增：复制图片到应用私有缓存目录（系统会自动清理，节省存储空间）
      try
      {
        String fileName = "temp_image_" + System.currentTimeMillis() + ".jpg";
        File cacheFile = new File(getCacheDir(), fileName);
        FileOutputStream fos = new FileOutputStream(cacheFile);
        fos.write(imageBytes);
        fos.close();
        currentImagePath = cacheFile.getAbsolutePath();
        FileLogger.i(TAG, "✅ [CACHE_FILE] 图片已缓存 | path=" + currentImagePath);
      }
      catch (Exception cacheEx)
      {
        FileLogger.e(TAG, "⚠️ [CACHE_FILE_ERROR] 缓存图片失败，但不影响 base64 流程", cacheEx);
        currentImagePath = null;
      }

      runOnUiThread(() -> {
        Toast.makeText(this, "✅ 图片已加载", Toast.LENGTH_SHORT).show();
      });


      // 🔥 新增：异步上传图片到 OSS（仿照 handleSelectedVideo 模式）
      isImageProcessing = true;
      final String pendingImagePath = currentImagePath;
      if (pendingImagePath != null)
      {
        new Thread(() -> {
          try
          {
            OssManager ossManager = new OssManager(SisterFutureActivity.this);
            ossManager.validateConfiguration();
            String objectKey = "sisterfuture/image-messages/" + System.currentTimeMillis() + "_" + new File(pendingImagePath).getName();
            JSONObject uploadResult = ossManager.uploadFile(new File(pendingImagePath), objectKey, false,
              OssManager.DEFAULT_URL_EXPIRY_SECONDS, null);
            currentImageRemoteUrl = uploadResult.getString("signedUrl");
            currentImageOssObjectKey = uploadResult.getString("objectKey");
            currentImageUrlExpiresAt = uploadResult.getLong("expiresAt");
            FileLogger.i(TAG, "✅ [IMAGE_OSS_UPLOAD] 图片已上传 OSS | url=" + currentImageRemoteUrl);
            runOnUiThread(() -> {
              Toast.makeText(SisterFutureActivity.this, "✅ 图片已上传OSS，可以发送", Toast.LENGTH_SHORT).show();
            });
          }
          catch (Exception ossEx)
          {
            FileLogger.e(TAG, "⚠️ [IMAGE_OSS_UPLOAD_FAILED] OSS 上传失败，保留 base64 兜底", ossEx);
            runOnUiThread(() -> {
              Toast.makeText(SisterFutureActivity.this, "⚠️ OSS上传失败，使用本地base64", Toast.LENGTH_SHORT).show();
            });
          }
          finally
          {
            isImageProcessing = false;
          }
        }, "UserImageProcessor").start();
      }
      FileLogger.i(TAG, "✅ [PROCESS] 图片处理完成 | Base64长度：" + (currentImageBase64 != null ? currentImageBase64.length() : 0));
    }
    catch (Exception e)
    {
      FileLogger.e(TAG, "❌ [IMAGE_ERROR] 加载图片失败", e);
      runOnUiThread(() -> {
        Toast.makeText(this, "❌ 图片加载失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
      });
    }
  }

  private void openMediaPicker()
  {
    FileLogger.d(TAG, "📂 [PICKER] 准备打开相册选择器...");

    Intent pickIntent = new Intent(Intent.ACTION_GET_CONTENT);
    pickIntent.setType("*/*");
    pickIntent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "video/*"});
    pickIntent.addCategory(Intent.CATEGORY_OPENABLE);
    try
    {
      startActivityForResult(pickIntent, 1001);
      FileLogger.d(TAG, "📷 [MEDIA_PICKER] 已打开图片/视频选择器");
    }
    catch (Exception e)
    {
      FileLogger.e(TAG, "❌ [IMAGE_PICKER_ERROR] 打开图片选择器失败", e);
      Toast.makeText(this, "❌ 无法打开相册：" + e.getMessage(), Toast.LENGTH_LONG).show();
    }
  }

  @Override
  protected void onActivityResult(int requestCode, int resultCode, Intent data)
  {
    super.onActivityResult(requestCode, resultCode, data);

    FileLogger.d(TAG, "🔄 [RESULT] 收到相册返回结果 | requestCode=" + requestCode + " | resultCode=" + resultCode);

    if (requestCode == 1001 && resultCode == RESULT_OK && data != null)
    {
      handleSelectedMedia(data);
    }
  }
  /**
   * 🔥 新增：从工具结果 JSONObject 中解析 attachments 字段
   * @param result 工具返回的结果 JSON
   * @return List<Attachment> 附件列表，没有则返回 null
   **/
  private List<Attachment> parseAttachments(JSONObject result)
  {
    try
    {
      if (result == null || !result.has("attachments"))
      {
        return null;
      }

      JSONArray attachmentsArray = result.optJSONArray("attachments");
      if (attachmentsArray == null || attachmentsArray.length() == 0)
      {
        return null;
      }

      List<Attachment> attachments = new ArrayList<>();

      for (int i = 0; i < attachmentsArray.length(); i++)
      {
        try
        {
          JSONObject attachmentJson = attachmentsArray.getJSONObject(i);

          Attachment attachment = new Attachment();
          attachment.setType(attachmentJson.optString("type", ""));
          attachment.setUrl(attachmentJson.optString("url", ""));

          // 解析 metadata
          JSONObject metadataJson = attachmentJson.optJSONObject("metadata");
          if (metadataJson != null)
          {
            AttachmentMetadata metadata = new AttachmentMetadata();

            if (metadataJson.has("width"))
            {
              metadata.setWidth(metadataJson.optInt("width"));
            }
            if (metadataJson.has("height"))
            {
              metadata.setHeight(metadataJson.optInt("height"));
            }
            if (metadataJson.has("size"))
            {
              metadata.setSize(metadataJson.optLong("size"));
            }
            if (metadataJson.has("duration"))
            {
              metadata.setDuration(metadataJson.optLong("duration"));
            }
            if (metadataJson.has("mimeType"))
            {
              metadata.setMimeType(metadataJson.optString("mimeType"));
            }

            attachment.setMetadata(metadata);
          }

          attachments.add(attachment);
          FileLogger.d(TAG, "  [parseAttachments] 已解析附件 #" + i + " | type=" + attachment.getType() + " | url=" + attachment.getUrl());
        }
        catch (Exception e)
        {
          FileLogger.e(TAG, "  [parseAttachments] 解析单个附件失败 | index=" + i, e);
        }
      }

      FileLogger.i(TAG, " [parseAttachments] 共解析 " + attachments.size() + " 个附件");
      return attachments;
    }
    catch (Exception e)
    {
      FileLogger.e(TAG, " [parseAttachments] 解析 attachments 失败", e);
      return null;
    }
  }
}