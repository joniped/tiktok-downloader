package com.vyke.digital.tiktok.downloader;

import android.os.Handler;
import android.os.Looper;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {
    private static final String BASE_URL = "https://tiktok-downkoader-api.vercel.app/";
    private static Retrofit retrofit = null;
    private static final ExecutorService backgroundExecutor = Executors.newSingleThreadExecutor();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface ResolveCallback {
        void onResolved(String resolvedUrl);
    }

    public static TikTokApiService getService() {
        if (retrofit == null) {
            OkHttpClient client = new OkHttpClient.Builder()
                    .connectTimeout(30, TimeUnit.SECONDS)
                    .readTimeout(30, TimeUnit.SECONDS)
                    .writeTimeout(30, TimeUnit.SECONDS)
                    .retryOnConnectionFailure(true)
                    .followRedirects(true)
                    .followSslRedirects(true)
                    .addInterceptor(new Interceptor() {
                        @Override
                        public Response intercept(Chain chain) throws IOException {
                            Request original = chain.request();
                            Request request = original.newBuilder()
                                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 10; Mobile) AppleWebKit/537.36")
                                    .header("Accept", "application/json")
                                    .method(original.method(), original.body())
                                    .build();
                            return chain.proceed(request);
                        }
                    })
                    .build();

            retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit.create(TikTokApiService.class);
    }

    /**
     * Resolves short URLs (vt.tiktok.com / vm.tiktok.com) to the final long URL
     * on the mobile device before calling the Vercel API.
     */
    public static void resolveShortUrl(final String inputUrl, final ResolveCallback callback) {
        backgroundExecutor.execute(new Runnable() {
            @Override
            public void run() {
                String finalUrl = inputUrl;
                try {
                    HttpURLConnection connection = (HttpURLConnection) new URL(inputUrl).openConnection();
                    connection.setInstanceFollowRedirects(false);
                    connection.setConnectTimeout(8000);
                    connection.setReadTimeout(8000);
                    connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 10; Mobile)");
                    connection.connect();

                    int responseCode = connection.getResponseCode();
                    if (responseCode == HttpURLConnection.HTTP_MOVED_PERM
                            || responseCode == HttpURLConnection.HTTP_MOVED_TEMP
                            || responseCode == 307
                            || responseCode == 308) {
                        String location = connection.getHeaderField("Location");
                        if (location != null && !location.isEmpty()) {
                            finalUrl = location;
                        }
                    }
                    connection.disconnect();
                } catch (Exception ignored) {
                    // Fall back to original URL if resolution fails
                }

                final String result = finalUrl;
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        callback.onResolved(result);
                    }
                });
            }
        });
    }
}
