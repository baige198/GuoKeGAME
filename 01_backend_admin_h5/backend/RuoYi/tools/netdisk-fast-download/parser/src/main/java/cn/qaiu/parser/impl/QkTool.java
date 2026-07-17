package cn.qaiu.parser.impl;

import cn.qaiu.WebClientVertxInit;
import cn.qaiu.entity.FileInfo;
import cn.qaiu.entity.ShareLinkInfo;
import cn.qaiu.parser.PanBase;
import cn.qaiu.util.CookieUtils;
import cn.qaiu.util.HeaderUtils;
import io.vertx.core.Future;
import io.vertx.core.MultiMap;
import io.vertx.core.Promise;
import io.vertx.core.http.HttpHeaders;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class QkTool extends PanBase {

    public static final String SHARE_URL_PREFIX = "https://pan.quark.cn/s/";

    private static final String TOKEN_URL = "https://drive-pc.quark.cn/1/clouddrive/share/sharepage/token";
    private static final String DETAIL_URL = "https://drive-pc.quark.cn/1/clouddrive/share/sharepage/detail";
    private static final String DOWNLOAD_URL = "https://drive-pc.quark.cn/1/clouddrive/file/download";
    private static final String SHARE_SAVE_URL = "https://drive-pc.quark.cn/1/clouddrive/share/sharepage/save";
    private static final String TASK_URL = "https://drive-pc.quark.cn/1/clouddrive/task";
    private static final String FLUSH_URL = "https://drive-pc.quark.cn/1/clouddrive/auth/pc/flush";

    private static final int BATCH_SIZE = 15;
    private static final int MAX_DIRECTORY_SCAN = 48;
    private static final int MAX_TASK_POLL = 12;

    private static volatile String cachedPuus = null;
    private static volatile long puusExpireTime = 0;
    private static final long PUUS_TTL_MS = 55 * 60 * 1000L;

    private final MultiMap commonHeaders = HeaderUtils.parseHeaders("""
            User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) quark-cloud-drive/2.5.20 Chrome/100.0.4896.160 Electron/18.3.5.4-b478491100 Safari/537.36 Channel/pckk_other_ch
            Accept: application/json, text/plain, */*
            Referer: https://pan.quark.cn/
            Origin: https://pan.quark.cn
            Accept-Language: zh-CN,zh;q=0.9
            Content-Type: application/json
            """);

    private MultiMap auths;

    public QkTool(ShareLinkInfo shareLinkInfo) {
        super(shareLinkInfo);
        if (shareLinkInfo.getOtherParam() != null && shareLinkInfo.getOtherParam().containsKey("auths")) {
            auths = (MultiMap) shareLinkInfo.getOtherParam().get("auths");
            String rawCookie = auths.get("cookie");
            if (rawCookie != null && !rawCookie.isEmpty()) {
                String cleanedCookie = rawCookie.replace("\r\n", "; ")
                        .replace("\n", "; ")
                        .replaceAll(";\\s*;", ";")
                        .trim();
                cleanedCookie = CookieUtils.filterUcQuarkCookie(cleanedCookie);

                if (cachedPuus != null && System.currentTimeMillis() < puusExpireTime) {
                    cleanedCookie = CookieUtils.updateCookieValue(cleanedCookie, "__puus", cachedPuus);
                    log.debug("Quark parser uses cached __puus, ttl={}s", (puusExpireTime - System.currentTimeMillis()) / 1000);
                }

                commonHeaders.set(HttpHeaders.COOKIE, cleanedCookie);
                auths.set("cookie", cleanedCookie);
            }
        }
        this.client = clientDisableUA;

        if (needRefreshPuus()) {
            refreshPuusCookie();
        }
    }

    private boolean needRefreshPuus() {
        String currentCookie = commonHeaders.get(HttpHeaders.COOKIE);
        if (currentCookie == null || !currentCookie.contains("__pus=")) {
            return false;
        }
        return cachedPuus == null || System.currentTimeMillis() >= puusExpireTime;
    }

    public Future<Boolean> refreshPuusCookie() {
        Promise<Boolean> refreshPromise = Promise.promise();
        String currentCookie = commonHeaders.get(HttpHeaders.COOKIE);
        if (currentCookie == null || !currentCookie.contains("__pus=")) {
            refreshPromise.complete(false);
            return refreshPromise.future();
        }

        client.getAbs(FLUSH_URL)
                .addQueryParam("pr", "ucpro")
                .addQueryParam("fr", "pc")
                .putHeaders(commonHeaders)
                .send()
                .onSuccess(res -> {
                    List<String> setCookies = res.cookies();
                    String newPuus = null;
                    for (String cookie : setCookies) {
                        if (cookie.startsWith("__puus=")) {
                            int endIndex = cookie.indexOf(';');
                            newPuus = endIndex > 0 ? cookie.substring(0, endIndex) : cookie;
                            break;
                        }
                    }
                    if (newPuus != null) {
                        String updatedCookie = CookieUtils.updateCookieValue(currentCookie, "__puus", newPuus);
                        commonHeaders.set(HttpHeaders.COOKIE, updatedCookie);
                        if (auths != null) {
                            auths.set("cookie", updatedCookie);
                        }
                        cachedPuus = newPuus;
                        puusExpireTime = System.currentTimeMillis() + PUUS_TTL_MS;
                        refreshPromise.complete(true);
                    } else {
                        refreshPromise.complete(false);
                    }
                })
                .onFailure(t -> refreshPromise.complete(false));
        return refreshPromise.future();
    }

    @Override
    public Future<String> parse() {
        String pwdId = shareLinkInfo.getShareKey();
        String passcode = shareLinkInfo.getSharePassword() == null ? "" : shareLinkInfo.getSharePassword();

        log.debug("Start parsing quark share {}", pwdId);

        JsonObject tokenBody = new JsonObject()
                .put("pwd_id", pwdId)
                .put("passcode", passcode);

        client.postAbs(TOKEN_URL)
                .addQueryParam("pr", "ucpro")
                .addQueryParam("fr", "pc")
                .putHeaders(commonHeaders)
                .sendJsonObject(tokenBody)
                .onSuccess(res -> {
                    JsonObject resJson = asJson(res);
                    if (resJson.getInteger("code") != 0) {
                        fail("Token request failed: {}", resJson.getString("message"));
                        return;
                    }

                    String stoken = resJson.getJsonObject("data").getString("stoken");
                    if (stoken == null || stoken.isBlank()) {
                        fail("Token request returned empty stoken");
                        return;
                    }

                    collectShareFiles(pwdId, stoken).onSuccess(fileEntries -> {
                        if (fileEntries == null || fileEntries.isEmpty()) {
                            fail("No valid file found in quark share");
                            return;
                        }

                        fileEntries.sort(Comparator.comparingLong(item -> -item.getLong("size", 0L)));

                        Map<String, JsonObject> fileMap = new HashMap<>();
                        for (JsonObject item : fileEntries) {
                            String fid = item.getString("fid");
                            if (fid != null && !fid.isBlank()) {
                                fileMap.put(fid, item);
                            }
                        }

                        resolveDownloadLinks(pwdId, stoken, fileEntries).onSuccess(downloadData -> {
                            if (downloadData == null || downloadData.isEmpty()) {
                                fail("Download link response is empty");
                                return;
                            }

                            JsonObject firstItem = downloadData.get(0);
                            String downloadUrl = firstItem.getString("download_url");
                            String fid = firstItem.getString("fid");
                            JsonObject matchedFile = fileMap.get(fid);
                            if (downloadUrl == null || downloadUrl.isBlank()) {
                                fail("Download link is empty");
                                return;
                            }

                            if (matchedFile != null) {
                                FileInfo fileInfo = new FileInfo();
                                fileInfo.setFileName(matchedFile.getString("file_name"))
                                        .setSize(matchedFile.getLong("size", 0L))
                                        .setPanType(shareLinkInfo.getType());
                                shareLinkInfo.getOtherParam().put("fileInfo", fileInfo);
                            }

                            Map<String, String> finalHeaders = new HashMap<>();
                            finalHeaders.put("User-Agent", commonHeaders.get("User-Agent"));
                            finalHeaders.put("Cookie", commonHeaders.get(HttpHeaders.COOKIE));
                            finalHeaders.put("Referer", "https://pan.quark.cn/");
                            completeWithMeta(downloadUrl, finalHeaders);
                        }).onFailure(t -> fail("Download link request failed: {}", t.getMessage()));
                    }).onFailure(t -> fail("Quark detail scan failed: {}", t.getMessage()));
                })
                .onFailure(t -> fail("Token request failed: {}", t.getMessage()));

        return promise.future();
    }

    private Future<List<JsonObject>> resolveDownloadLinks(String pwdId, String stoken, List<JsonObject> fileEntries) {
        Promise<List<JsonObject>> resolvePromise = Promise.promise();
        List<String> fileIds = new ArrayList<>();
        for (JsonObject item : fileEntries) {
            String fid = item.getString("fid");
            if (fid != null && !fid.isBlank()) {
                fileIds.add(fid);
            }
        }
        if (fileIds.isEmpty()) {
            resolvePromise.fail("no valid file id found in quark share");
            return resolvePromise.future();
        }

        getDownloadLinks(fileIds).onSuccess(downloadData -> {
            if (downloadData != null && !downloadData.isEmpty()) {
                resolvePromise.complete(downloadData);
                return;
            }
            saveShareFilesAndGetDownloadLinks(pwdId, stoken, fileEntries)
                    .onSuccess(resolvePromise::complete)
                    .onFailure(resolvePromise::fail);
        }).onFailure(t -> {
            log.warn("Quark direct download failed, fallback to share save. message={}", t.getMessage());
            saveShareFilesAndGetDownloadLinks(pwdId, stoken, fileEntries)
                    .onSuccess(resolvePromise::complete)
                    .onFailure(resolvePromise::fail);
        });
        return resolvePromise.future();
    }

    private Future<List<JsonObject>> collectShareFiles(String pwdId, String stoken) {
        Promise<List<JsonObject>> collectPromise = Promise.promise();
        List<String> pendingDirs = new ArrayList<>();
        pendingDirs.add("0");
        scanDirectoriesBreadthFirst(pwdId, stoken, pendingDirs, new HashSet<>(), new ArrayList<>(), MAX_DIRECTORY_SCAN, collectPromise);
        return collectPromise.future();
    }

    private void scanDirectoriesBreadthFirst(String pwdId,
                                             String stoken,
                                             List<String> pendingDirs,
                                             Set<String> visitedDirs,
                                             List<JsonObject> collectedFiles,
                                             int remainingScan,
                                             Promise<List<JsonObject>> collectPromise) {
        if (collectPromise.future().isComplete()) {
            return;
        }
        if (remainingScan <= 0 || pendingDirs.isEmpty()) {
            collectPromise.complete(collectedFiles);
            return;
        }

        String currentDir = pendingDirs.remove(0);
        if (!visitedDirs.add(currentDir)) {
            scanDirectoriesBreadthFirst(pwdId, stoken, pendingDirs, visitedDirs, collectedFiles, remainingScan - 1, collectPromise);
            return;
        }

        fetchDetailList(pwdId, stoken, currentDir).onSuccess(fileList -> {
            if (fileList != null) {
                for (int i = 0; i < fileList.size(); i++) {
                    JsonObject item = fileList.getJsonObject(i);
                    if (isValidFileItem(item)) {
                        collectedFiles.add(item);
                    } else if (item != null && item.getBoolean("dir", false)) {
                        String childFid = item.getString("fid");
                        if (childFid != null && !childFid.isBlank() && !visitedDirs.contains(childFid)) {
                            pendingDirs.add(childFid);
                        }
                    }
                }
            }
            scanDirectoriesBreadthFirst(pwdId, stoken, pendingDirs, visitedDirs, collectedFiles, remainingScan - 1, collectPromise);
        }).onFailure(collectPromise::fail);
    }

    private Future<JsonArray> fetchDetailList(String pwdId, String stoken, String pdirFid) {
        Promise<JsonArray> detailPromise = Promise.promise();
        client.getAbs(DETAIL_URL)
                .addQueryParam("pr", "ucpro")
                .addQueryParam("fr", "pc")
                .addQueryParam("pwd_id", pwdId)
                .addQueryParam("stoken", stoken)
                .addQueryParam("pdir_fid", pdirFid)
                .addQueryParam("_page", "1")
                .addQueryParam("_size", "100")
                .addQueryParam("_fetch_total", "1")
                .putHeaders(commonHeaders)
                .send()
                .onSuccess(res -> {
                    JsonObject resJson = asJson(res);
                    if (resJson.getInteger("code") != 0) {
                        detailPromise.fail("detail code=" + resJson.getInteger("code") + ", message=" + resJson.getString("message"));
                        return;
                    }
                    JsonObject data = resJson.getJsonObject("data");
                    JsonArray fileList = data == null ? null : data.getJsonArray("list");
                    detailPromise.complete(fileList == null ? new JsonArray() : fileList);
                })
                .onFailure(t -> detailPromise.fail("detail request failed: " + t.getMessage()));
        return detailPromise.future();
    }

    private boolean isValidFileItem(JsonObject item) {
        return item != null && (item.getBoolean("file", false) || item.getString("obj_category") != null);
    }

    private Future<List<JsonObject>> saveShareFilesAndGetDownloadLinks(String pwdId, String stoken, List<JsonObject> fileEntries) {
        Promise<List<JsonObject>> savePromise = Promise.promise();
        if (fileEntries == null || fileEntries.isEmpty()) {
            savePromise.fail("no file entries available for quark share save");
            return savePromise.future();
        }

        JsonObject primaryFile = fileEntries.get(0);
        String fid = primaryFile.getString("fid");
        String fidToken = primaryFile.getString("share_fid_token");
        String currentDir = primaryFile.getString("pdir_fid");
        if (currentDir == null || currentDir.isBlank()) {
            currentDir = "0";
        }
        if (fid == null || fid.isBlank() || fidToken == null || fidToken.isBlank()) {
            savePromise.fail("share file token is missing");
            return savePromise.future();
        }

        JsonObject saveBody = new JsonObject()
                .put("fid_list", new JsonArray().add(fid))
                .put("fid_token_list", new JsonArray().add(fidToken))
                .put("to_pdir_fid", "0")
                .put("pwd_id", pwdId)
                .put("stoken", stoken)
                .put("pdir_fid", currentDir)
                .put("scene", "link");

        client.postAbs(SHARE_SAVE_URL)
                .addQueryParam("pr", "ucpro")
                .addQueryParam("fr", "pc")
                .putHeaders(commonHeaders)
                .sendJsonObject(saveBody)
                .onSuccess(res -> {
                    JsonObject resJson = asJson(res);
                    if (resJson.getInteger("code") != 0) {
                        savePromise.fail("share save failed: code=" + resJson.getInteger("code") + ", message=" + resJson.getString("message"));
                        return;
                    }
                    JsonObject data = resJson.getJsonObject("data");
                    String taskId = data == null ? null : data.getString("task_id");
                    if (taskId == null || taskId.isBlank()) {
                        savePromise.fail("share save returned empty task id");
                        return;
                    }
                    pollSaveTaskAndDownload(taskId, MAX_TASK_POLL, savePromise);
                })
                .onFailure(t -> savePromise.fail("share save request failed: " + t.getMessage()));

        return savePromise.future();
    }

    private void pollSaveTaskAndDownload(String taskId, int remainTimes, Promise<List<JsonObject>> promise) {
        if (promise.future().isComplete()) {
            return;
        }
        if (remainTimes <= 0) {
            promise.fail("share save task timeout");
            return;
        }

        client.getAbs(TASK_URL)
                .addQueryParam("pr", "ucpro")
                .addQueryParam("fr", "pc")
                .addQueryParam("task_id", taskId)
                .putHeaders(commonHeaders)
                .send()
                .onSuccess(res -> {
                    JsonObject resJson = asJson(res);
                    if (resJson.getInteger("code") != 0) {
                        promise.fail("task query failed: code=" + resJson.getInteger("code") + ", message=" + resJson.getString("message"));
                        return;
                    }

                    JsonObject data = resJson.getJsonObject("data");
                    int status = data == null ? -1 : data.getInteger("status", -1);
                    if (status == 2) {
                        List<String> savedFids = extractSavedFids(data);
                        if (savedFids.isEmpty()) {
                            promise.fail("share save task finished but saved file id is missing");
                            return;
                        }
                        getDownloadLinks(savedFids).onSuccess(promise::complete).onFailure(promise::fail);
                        return;
                    }
                    if (status < 0 || status == 3 || status == 4) {
                        promise.fail("share save task failed, status=" + status);
                        return;
                    }
                    WebClientVertxInit.get().setTimer(800, id -> pollSaveTaskAndDownload(taskId, remainTimes - 1, promise));
                })
                .onFailure(t -> promise.fail("task query request failed: " + t.getMessage()));
    }

    private List<String> extractSavedFids(JsonObject taskData) {
        List<String> savedFids = new ArrayList<>();
        if (taskData == null) {
            return savedFids;
        }

        JsonObject saveAs = taskData.getJsonObject("save_as");
        if (saveAs != null) {
            appendStringArray(savedFids, saveAs.getJsonArray("save_as_top_fids"));
            appendStringArray(savedFids, saveAs.getJsonArray("save_as_fids"));
        }

        JsonObject taskResult = taskData.getJsonObject("task_result");
        if (taskResult != null) {
            appendStringArray(savedFids, taskResult.getJsonArray("save_as_top_fids"));
            appendStringArray(savedFids, taskResult.getJsonArray("save_as_fids"));
        }

        appendStringArray(savedFids, taskData.getJsonArray("save_as_top_fids"));
        appendStringArray(savedFids, taskData.getJsonArray("save_as_fids"));
        return savedFids;
    }

    private void appendStringArray(List<String> target, JsonArray source) {
        if (source == null || source.isEmpty()) {
            return;
        }
        for (int i = 0; i < source.size(); i++) {
            String value = source.getString(i);
            if (value != null && !value.isBlank() && !target.contains(value)) {
                target.add(value);
            }
        }
    }

    private Future<List<JsonObject>> getDownloadLinks(List<String> fileIds) {
        Promise<List<JsonObject>> batchPromise = Promise.promise();
        JsonObject downloadBody = new JsonObject()
                .put("fids", new JsonArray(fileIds.subList(0, Math.min(fileIds.size(), BATCH_SIZE))));

        client.postAbs(DOWNLOAD_URL)
                .addQueryParam("pr", "ucpro")
                .addQueryParam("fr", "pc")
                .putHeaders(commonHeaders)
                .sendJsonObject(downloadBody)
                .onSuccess(res -> {
                    JsonObject resJson = asJson(res);
                    if (resJson.getInteger("code") == 0) {
                        List<JsonObject> list = new ArrayList<>();
                        JsonArray data = resJson.getJsonArray("data");
                        if (data != null) {
                            for (int i = 0; i < data.size(); i++) {
                                list.add(data.getJsonObject(i));
                            }
                        }
                        batchPromise.complete(list);
                    } else {
                        log.error("Quark download API returned code={}, message={}", resJson.getInteger("code"), resJson.getString("message"));
                        batchPromise.fail("error code=" + resJson.getInteger("code"));
                    }
                })
                .onFailure(t -> batchPromise.fail(t.getMessage()));

        return batchPromise.future();
    }

    @Override
    public Future<List<FileInfo>> parseFileList() {
        return Future.succeededFuture(new ArrayList<>());
    }

    @Override
    public Future<String> parseById() {
        return Future.succeededFuture("");
    }
}
