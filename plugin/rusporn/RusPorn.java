package utl.xmaster.plugin.rusporn;

import android.util.Log;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import utl.xmaster.Model.VideoModel;
import utl.xmaster.SourceManager.SourceManager;

public class RusPorn implements SourceManager.Scraper {

    private static final String TAG = "RUSPORN";

    private static final String BASE_URL = "https://en.ruspornxxx.top/";

    private static final String USER_AGENT =
            "Mozilla/5.0 (Linux; Android 11; Mobile) AppleWebKit/537.36 "
                    + "Chrome/120.0.0.0 Mobile Safari/537.36";

    private String nextPageUrl = null;

    private boolean hasMore = false;

    private boolean loading = false;

    @Override
    public void load(SourceManager.Callback callback) {

        synchronized (this) {

            if (loading) {
                callback.onError("RusPorn is already loading");
                return;
            }

            loading = true;
            nextPageUrl = null;
            hasMore = false;
        }

        requestPage(BASE_URL, false, callback);
    }

    @Override
    public void loadNext(SourceManager.Callback callback) {

        String url;

        synchronized (this) {

            if (loading) {
                callback.onError("RusPorn is already loading");
                return;
            }

            if (!hasMore || nextPageUrl == null || nextPageUrl.isEmpty()) {
                callback.onFinish(false);
                return;
            }

            url = nextPageUrl;
            nextPageUrl = null;
            hasMore = false;
            loading = true;
        }

        requestPage(url, true, callback);
    }

    private void requestPage(
            final String pageUrl,
            final boolean isNextPage,
            final SourceManager.Callback callback) {

        new Thread(() -> {

            try {

                Document doc = Jsoup.connect(pageUrl)
                        .userAgent(USER_AGENT)
                        .header("Accept-Language", "en-US,en;q=0.9")
                        .timeout(25000)
                        .followRedirects(true)
                        .get();

                Elements cards = doc.select("div#preview");

                for (Element card : cards) {

                    Element image = card.selectFirst("div.preview-images img");
                    Element name = card.selectFirst("div.preview-name a");

                    if (name == null) {
                        continue;
                    }

                    String title = name.text().trim();
                    String itemUrl = name.absUrl("href");

                    if (title.isEmpty() || itemUrl.isEmpty()) {
                        continue;
                    }

                    String poster = "";

                    if (image != null) {

                        poster = image.absUrl("src");

                        if (poster.isEmpty()) {
                            poster = image.absUrl("data-src");
                        }

                        if (poster.isEmpty()) {
                            poster = image.absUrl("data-original");
                        }
                    }

                    VideoModel model = new VideoModel();

                    model.setTitle(title);
                    model.setPoster(poster);
                    model.setUrl(itemUrl);

                    callback.onData(model);
                }

                String foundNextPage = null;

                Element nextButton =
                        doc.selectFirst("div.mobnavigation a:contains(Next)[href]");

                if (nextButton != null) {

                    String nextUrl = nextButton.absUrl("href");

                    if (!nextUrl.isEmpty() && !nextUrl.equals(pageUrl)) {
                        foundNextPage = nextUrl;
                    }
                }

                boolean more;

                synchronized (this) {

                    nextPageUrl = foundNextPage;
                    hasMore = foundNextPage != null;
                    loading = false;
                    more = hasMore;
                }

                Log.d(TAG, "Loaded: " + pageUrl + " | Next: " + foundNextPage);

                callback.onFinish(more);

            } catch (Exception e) {

                synchronized (this) {

                    loading = false;

                    // Keep the URL so a failed next page can be retried
                    if (isNextPage) {
                        nextPageUrl = pageUrl;
                        hasMore = true;
                    } else {
                        nextPageUrl = null;
                        hasMore = false;
                    }
                }

                callback.onError(e.toString());
            }

        }).start();
    }
}
