package me.rainma22.raymond;

import org.apache.commons.collections4.map.LRUMap;
import org.apache.commons.lang3.RandomStringUtils;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.downloader.Request;
import org.schabi.newpipe.extractor.downloader.Response;
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException;

import me.rainma22.raymond.options.CachingOptions;
import me.rainma22.raymond.options.GlobalOptions;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.*;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class DownloaderImpl extends Downloader {
    private record CachedRecord(Instant expiresOn, Response response) {
    }

    private final CachingOptions cachingOptions = GlobalOptions.getGlobalOptions().getInternalCaching();
    private LRUMap<Request, CachedRecord> cache = new LRUMap<>(cachingOptions.getDownloaderCache());
    private HttpClient client;

    private static final String USER_AGENT = "Mozilla/5.0 (X11; Linux x86_64; rv:150.0) Gecko/20100101 Firefox/150.0";

    public DownloaderImpl() {
        client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.ALWAYS)
                .connectTimeout(Duration.ofMillis(1000))
                .build();
    }

    @Override
    public Response execute(Request request) throws IOException, ReCaptchaException, UnsupportedEncodingException {
        var cached = cache.get(request);
        if (cached != null) {
            if (cached.expiresOn().isAfter(Instant.now())) {
                return cached.response();
            }
        }

        URL target;
        try {
            target = URI.create(request.url()).toURL();
        } catch (IllegalArgumentException e) {
            MalformedURLException mue = new MalformedURLException();
            mue.addSuppressed(e);
            throw mue;
        }
        var res = execute(target, request.httpMethod(), request.dataToSend(), request.headers());
        var resHeaders = res.responseHeaders();
        List<String> cacheControls = resHeaders.getOrDefault("Cache-Control", List.of());

        if (!cacheControls.contains("no-store")) {
            var maxAgeField = cacheControls.stream().filter(x -> x.startsWith("max-age="))
                    .findAny();
            if (maxAgeField.isPresent()) {
                var ageField = resHeaders.getOrDefault("Age", List.of());
                long age = 0;
                if (!ageField.isEmpty())
                    age = Long.parseLong(ageField.getFirst());

                var maxAge = maxAgeField.map(x -> x.substring("max-age=".length())).map(x -> Long.parseLong(x)).get();
                var expiresOn = maxAge - age;
                cache.put(request, new CachedRecord(Instant.now().plus(Duration.ofSeconds(expiresOn)), res));
            } else if (resHeaders.get("Expires") != null) {
                var expiry = resHeaders.get("Expires").getFirst();
                try {
                    Instant expiresOn = Instant.from(DateTimeFormatter.RFC_1123_DATE_TIME.parse(expiry));
                    cache.put(request, new CachedRecord(expiresOn, res));
                } catch (Exception e) {
                    cache.put(request, new CachedRecord(Instant.now().plus(Duration.ofSeconds(3)), res));
                }
            } else {
                cache.put(request, new CachedRecord(Instant.now().plus(Duration.ofSeconds(3)), res));
            }
            // DateTimeFormatter.ISO_DATE_TIME
            // var expires =
        }

        return res;
    }

    private Response execute(URL url, String method, byte[] dataToSend, Map<String, List<String>> header)
            throws IOException, ReCaptchaException, UnsupportedEncodingException {
        try {
            HttpRequest.Builder reqBuilder = HttpRequest.newBuilder(url.toURI());
            reqBuilder.header("User-Agent", USER_AGENT);
            reqBuilder.method(method, dataToSend == null ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofByteArray(dataToSend));
            header.forEach((key, values) -> {
                values.forEach((value) -> {
                    reqBuilder.header(key, value);
                });
            });
            if (!header.containsKey("si")) {
                reqBuilder.header("si", RandomStringUtils.insecure().nextAlphanumeric(16));
            }

            HttpRequest req = reqBuilder.build();
            HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());

            int status = res.statusCode();
            String dataString = res.body();

            var result = new Response(status, "",
                    res.headers().map(), dataString, url.toString());
            return result;
        } catch (URISyntaxException | InterruptedException e) {
            throw new IOException(e);
        }
    }
}
