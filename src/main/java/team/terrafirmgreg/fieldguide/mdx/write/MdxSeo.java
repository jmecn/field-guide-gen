package team.terrafirmgreg.fieldguide.mdx.write;

import team.terrafirmgreg.fieldguide.mdx.MdxLinkContext;

/** SEO helpers for MDX frontmatter (site-relative paths, not absolute URLs). */
public final class MdxSeo {

    public static final String DEFAULT_OG_IMAGE = "/logo.png";
    public static final String SPLASH_IMAGE = MdxLinkContext.DEFAULT_SITE_BASE + "/_images/splash.png";

    private MdxSeo() {}

    public static String ogImagePath(String previewImage) {
        String cleaned = cleanAssetPath(previewImage);
        if (cleaned == null || cleaned.isBlank()) {
            return DEFAULT_OG_IMAGE;
        }
        return MdxLinkContext.DEFAULT_SITE_BASE + "/" + cleaned;
    }

    public static String cleanAssetPath(String iconPath) {
        if (iconPath == null) {
            return "";
        }
        return iconPath.replace("../../", "").replace("..\\..\\", "");
    }
}
