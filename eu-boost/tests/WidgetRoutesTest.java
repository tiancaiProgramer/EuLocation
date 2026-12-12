package com.ux5.hyperos3.perappcn;

public class WidgetRoutesTest {
    public static void main(String[] args) {
        String root = "https://store.assistant.miui.com/component/store/";
        String proxy = "https://provider.xiaomi.eu/appvault/widget/";
        String origin = root + "homePage";
        String mapped = proxy + "home.php";
        if (!WidgetRoutes.matches(origin, mapped)
            || !WidgetRoutes.matches(root+"page", proxy+"page.php")
            || !WidgetRoutes.matches(root+"search/getSearchListByType", proxy+"search/groups.php")
            || !WidgetRoutes.matches(root+"search/getCardList?q=1",proxy+"search/widgets.php?q=1"))
            throw new AssertionError("expected widget route");
        for (String invalid : new String[]{null, "", root+"syncAppInfo", root+"page", root+"../homePage",
                origin+"#fragment", origin.replace("https:", "http:"), origin.replace("store.", "preview.store."),
                origin.replace(".com", ".com.example.org"), origin.replace("store.", "bad@store."),
                origin.replace("homePage","%68omePage"), "https://store.assistant.miui.com/msd/shortcut/top"}) {
            if (WidgetRoutes.matches(invalid, mapped)) throw new AssertionError("unexpected source");
        }
        for (String invalid : new String[]{null, origin, proxy+"detail.php", mapped+"/", mapped.replace("https:", "http:"),
                mapped.replace("provider.", "proxy."), mapped.replace("/widget/", "/shortcut/")}) {
            if (WidgetRoutes.matches(origin, invalid)) throw new AssertionError("unexpected target");
        }
        System.out.println("WidgetRoutes: passed 4 positive and 19 negative cases");
    }
}
