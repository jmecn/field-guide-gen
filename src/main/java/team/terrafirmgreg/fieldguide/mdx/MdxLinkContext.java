package team.terrafirmgreg.fieldguide.mdx;

/**
 * Resolves Patchouli {@code $(l:…)} targets to Fumadocs entry URLs.
 */
public record MdxLinkContext(String locale, String siteBasePath) {

    public static final String DEFAULT_SITE_BASE = "/modern/field-guide";

    public MdxLinkContext {
        if (siteBasePath == null || siteBasePath.isBlank()) {
            siteBasePath = DEFAULT_SITE_BASE;
        }
        if (siteBasePath.endsWith("/")) {
            siteBasePath = siteBasePath.substring(0, siteBasePath.length() - 1);
        }
    }

    /** {@code getting_started/food_and_water#basics} or {@code tfc:getting_started/food_and_water#basics}. */
    public String entryHref(String patchouliLink) {
        String path = patchouliLink == null ? "" : patchouliLink.trim();
        if (path.contains(":")) {
            path = path.substring(path.indexOf(':') + 1);
        }
        int hash = path.indexOf('#');
        String anchor = hash >= 0 ? path.substring(hash) : "";
        String slug = hash >= 0 ? path.substring(0, hash) : path;
        int slash = slug.indexOf('/');
        if (slash <= 0) {
            return siteBasePath + "/" + locale + "/" + slug + anchor;
        }
        String category = slug.substring(0, slash);
        String entry = slug.substring(slash + 1);
        return siteBasePath + "/" + locale + "/" + category + "/" + entry + anchor;
    }
}
