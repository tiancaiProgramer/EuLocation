package com.ux5.hyperos3.perappcn;

import java.net.URI;

/** Only accept exact pairs observed in the verified EU store adapter. */
final class WidgetRoutes {
    private static final String STORE = "store.assistant.miui.com";
    private static final String EU = "provider.xiaomi.eu";

    static boolean matches(String original, String mapped) {
        try {
            URI from = URI.create(original);
            URI to = URI.create(mapped);
            if (!secure(from, STORE) || !secure(to, EU)) return false;
            String page = switch (from.getRawPath()) {
                case "/component/store/homePage" -> "home";
                case "/component/store/page" -> "page";
                case "/component/store/config" -> "config";
                case "/component/store/firstRecommendJudge" -> "firstrecommendcheck";
                case "/component/store/firstRecommendPage" -> "firstrecommend";
                case "/component/store/stackRecommendPage" -> "stackrecommend";
                case "/component/store/subfiedPage" -> "subfield";
                case "/component/store/updateInfo" -> "update";
                case "/component/store/expand/app" -> "expandapp";
                case "/component/store/impl/editConfig" -> "editconfig";
                case "/component/store/impl/tail" -> "detail";
                case "/component/store/search/getCardList" -> "search/widgets";
                case "/component/store/search/getFilterList" -> "search/filters";
                case "/component/store/search/getSearchListByType" -> "search/groups";
                case "/component/store/search/recommend/word" -> "search/hotwords";
                default -> null;
            };
            return page != null && to.getRawPath().equals("/appvault/widget/" + page + ".php");
        } catch (IllegalArgumentException | NullPointerException ignored) {
            return false;
        }
    }

    private static boolean secure(URI uri, String host) {
        return "https".equals(uri.getScheme()) && host.equals(uri.getRawAuthority())
                && uri.getRawFragment() == null;
    }
    private WidgetRoutes() {}
}
