package org.vaadin.addons.dramafinder.element;

import java.util.Locale;
import java.util.regex.Pattern;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.vaadin.addons.dramafinder.element.query.ComponentQuery;
import org.vaadin.addons.dramafinder.element.query.Findable;
import org.vaadin.addons.dramafinder.element.shared.HasStyleElement;
import org.vaadin.addons.dramafinder.element.shared.HasTooltipElement;
import org.vaadin.addons.dramafinder.element.utils.IdLocator;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.vaadin.addons.dramafinder.element.utils.AssertionWaits.assertEventually;

/**
 * PlaywrightElement for {@code <vaadin-icon>}.
 * <p>
 * Reads and asserts which icon is shown: the name of an icon from an icon set
 * (Flow's {@code Icon}) or the source of a standalone SVG (Flow's
 * {@code SvgIcon}). An icon that uses one has no value for the other.
 */
@PlaywrightElement(IconElement.FIELD_TAG_NAME)
public class IconElement extends VaadinElement implements HasStyleElement, HasTooltipElement,
        Findable<ComponentQuery<IconElement>> {

    public static final String FIELD_TAG_NAME = "vaadin-icon";
    public static final String ICON_ATTRIBUTE = "icon";

    /**
     * Create an {@code IconElement} from an existing locator.
     *
     * @param locator the locator for the {@code <vaadin-icon>} element
     */
    public IconElement(Locator locator) {
        super(locator);
    }

    /**
     * Get the name of the icon, with its icon set: {@code vaadin:check} for
     * {@code VaadinIcon.CHECK}.
     *
     * @return the {@code icon} attribute, or {@code null} when the icon does not
     *         come from an icon set (an SVG source or a font icon, for which the
     *         component leaves the attribute empty)
     */
    public String getIconName() {
        return emptyToNull(getLocator().getAttribute(ICON_ATTRIBUTE));
    }

    /**
     * Assert that the icon is the given {@code VaadinIcon} or {@code LumoIcon},
     * e.g. {@code assertIcon(VaadinIcon.CHECK)}, retrying until the timeout.
     * For any other icon set, use {@link #assertIcon(String)}.
     *
     * @param icon a constant of Flow's {@code VaadinIcon} or {@code LumoIcon};
     *             not {@code null}
     * @throws IllegalArgumentException if {@code icon} belongs to another enum
     */
    public void assertIcon(Enum<?> icon) {
        // Enum<?> rather than VaadinIcon: with a Vaadin type in an overload, no call to
        // assertIcon, not even with a String, compiles in a test project without Flow.
        assertIcon(toIconName(icon));
    }

    /**
     * Assert the name of the icon, retrying until the timeout. A fallback for
     * custom icon sets: prefer {@link #assertIcon(Enum)} for the Vaadin and
     * Lumo icons.
     *
     * @param iconName the full name including the icon set, e.g.
     *                 {@code my-icons:logo}; a {@code null} variable asserts
     *                 that the icon does not come from an icon set, which
     *                 {@link #assertNoIconName()} says directly
     */
    public void assertIcon(String iconName) {
        if (iconName != null) {
            assertThat(getLocator()).hasAttribute(ICON_ATTRIBUTE, iconName);
        } else {
            // an SVG or font icon has an empty attribute
            assertThat(getLocator()).not().hasAttribute(ICON_ATTRIBUTE, Pattern.compile(".+"));
        }
    }

    /**
     * Assert that the icon does not come from an icon set (an SVG source or a
     * font icon), retrying until the timeout.
     */
    public void assertNoIconName() {
        assertIcon((String) null);
    }

    /**
     * Get the source of a standalone SVG icon, as set on the component: a URL
     * or a {@code data:image/svg+xml} string.
     *
     * @return the {@code src} property, or {@code null} when the icon has no
     *         source (an icon from an icon set or a font icon)
     */
    public String getSrc() {
        return emptyToNull((String) getProperty("src"));
    }

    /**
     * Assert the source of a standalone SVG icon, retrying until the timeout.
     *
     * @param src the full source, or {@code null} to assert that the icon has
     *            no source
     */
    public void assertSrc(String src) {
        if (src != null) {
            assertThat(getLocator()).hasJSProperty("src", src);
        } else {
            assertEventually(getLocator().page(), "Icon src", this::getSrc, (String) null);
        }
    }

    /** The name Flow gives the icon of a {@code VaadinIcon} or {@code LumoIcon} constant. */
    static String toIconName(Enum<?> icon) {
        String iconSet = switch (icon.getDeclaringClass().getName()) {
            case "com.vaadin.flow.component.icon.VaadinIcon" -> "vaadin";
            case "com.vaadin.flow.theme.lumo.LumoIcon" -> "lumo";
            default -> throw new IllegalArgumentException("Not a VaadinIcon or LumoIcon: "
                    + icon.getDeclaringClass().getName() + "." + icon.name()
                    + ". Use assertIcon(String) with the full icon name.");
        };
        return iconSet + ":" + icon.name().toLowerCase(Locale.ENGLISH).replace('_', '-');
    }

    private static String emptyToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }

    // ── Lookup by id or test id ────────────────────────────────────────

    /**
     * Get an {@code IconElement} by its {@code id}, searching the entire page.
     * <p>
     * A fallback for a component without a user-visible name: prefer the label or
     * text lookups when there is one. The id must match in full; two components
     * with that id fail with a strict-mode error.
     *
     * @param page the Playwright page
     * @param id   the full {@code id}
     * @return the matching {@code IconElement}
     */
    public static IconElement getById(Page page, String id) {
        return new IconElement(IdLocator.byId(page, FIELD_TAG_NAME, id));
    }

    /**
     * Get an {@code IconElement} by its {@code id}, scoped to the given locator.
     * <p>
     * A fallback for a component without a user-visible name. The id must match in
     * full; two components with that id inside the scope fail with a strict-mode
     * error.
     *
     * @param locator the locator whose subtree is searched
     * @param id      the full {@code id}
     * @return the matching {@code IconElement}
     */
    public static IconElement getById(Locator locator, String id) {
        return new IconElement(IdLocator.byId(locator, FIELD_TAG_NAME, id));
    }

    /**
     * Get an {@code IconElement} by its test id, searching the entire page.
     * <p>
     * The test id is Playwright's test id attribute, {@code data-testid} unless
     * reconfigured — the attribute Flow's {@code Component.setTestId(String)} sets.
     * A fallback for a component without a user-visible name; it must match in
     * full, and two components with that test id fail with a strict-mode error.
     *
     * @param page   the Playwright page
     * @param testId the full test id
     * @return the matching {@code IconElement}
     */
    public static IconElement getByTestId(Page page, String testId) {
        return new IconElement(IdLocator.byTestId(page, FIELD_TAG_NAME, testId));
    }

    /**
     * Get an {@code IconElement} by its test id, scoped to the given locator.
     * <p>
     * See {@link #getByTestId(Page, String)}; only components inside the scope are
     * considered.
     *
     * @param locator the locator whose subtree is searched
     * @param testId  the full test id
     * @return the matching {@code IconElement}
     */
    public static IconElement getByTestId(Locator locator, String testId) {
        return new IconElement(IdLocator.byTestId(locator, FIELD_TAG_NAME, testId));
    }
}
