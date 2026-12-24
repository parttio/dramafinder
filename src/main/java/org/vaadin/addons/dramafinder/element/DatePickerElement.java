package org.vaadin.addons.dramafinder.element;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import org.vaadin.addons.dramafinder.element.query.ElementQueries;
import org.vaadin.addons.dramafinder.element.query.Findable;
import org.vaadin.addons.dramafinder.element.query.InputFieldQuery;
import org.vaadin.addons.dramafinder.element.shared.FocusableElement;
import org.vaadin.addons.dramafinder.element.shared.HasAccessibleDescriptionElement;
import org.vaadin.addons.dramafinder.element.shared.HasAriaLabelElement;
import org.vaadin.addons.dramafinder.element.shared.HasClearButtonElement;
import org.vaadin.addons.dramafinder.element.shared.HasEnabledElement;
import org.vaadin.addons.dramafinder.element.shared.HasHelperElement;
import org.vaadin.addons.dramafinder.element.shared.HasInputFieldElement;
import org.vaadin.addons.dramafinder.element.shared.HasLabelElement;
import org.vaadin.addons.dramafinder.element.shared.HasPlaceholderElement;
import org.vaadin.addons.dramafinder.element.shared.HasThemeElement;
import org.vaadin.addons.dramafinder.element.shared.HasTooltipElement;
import org.vaadin.addons.dramafinder.element.shared.HasValidationPropertiesElement;
import org.vaadin.addons.dramafinder.element.utils.IdLocator;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/**
 * PlaywrightElement for {@code <vaadin-date-picker>}.
 * <p>
 * Adds convenience methods for {@link LocalDate} values and lookup by label.
 * {@link #setValue(String)} types into the input as a user does, so text the
 * picker cannot parse goes down the real bad-input path. The state of a single
 * date (disabled, part names) is read from the calendar, which is opened for
 * the read when it is closed.
 */
@PlaywrightElement(DatePickerElement.FIELD_TAG_NAME)
public class DatePickerElement extends VaadinElement implements HasInputFieldElement, HasValidationPropertiesElement,
        HasClearButtonElement, HasPlaceholderElement, HasThemeElement, FocusableElement, HasAriaLabelElement,
        HasAccessibleDescriptionElement,
        HasEnabledElement, HasTooltipElement, HasLabelElement, HasHelperElement,
        Findable<InputFieldQuery<DatePickerElement>> {

    public static final String FIELD_TAG_NAME = "vaadin-date-picker";

    /**
     * Scroll the open calendar to a date and return the accessible name of its
     * cell, once the calendar has rendered it and the picker's date metadata
     * provider, if any (Vaadin 25.3+), has answered for its month; {@code null}
     * after ten seconds.
     */
    private static final String SHOW_DATE_SCRIPT = """
            async (el, [year, month, day]) => {
              const date = new Date(year, month - 1, day);
              const content = el._overlayContent;
              const metadata = el._dateMetadataController;
              content.scrollToDate(date);
              metadata?.ensureRangeLoaded(date, date);
              const end = performance.now() + 10000;
              while (performance.now() < end) {
                await new Promise(requestAnimationFrame);
                if (metadata?.isMonthPending(date)) continue;
                for (const calendar of content.querySelectorAll('vaadin-month-calendar')) {
                  await calendar.updateComplete;
                  const cell = [...calendar.shadowRoot.querySelectorAll('[part~=date]')]
                    .find(c => c.date?.getTime() === date.getTime());
                  // Since Vaadin 25.4 a button inside the cell carries the name.
                  if (cell) return (cell.querySelector('[aria-label]') ?? cell).getAttribute('aria-label');
                }
              }
              return null;
            }
            """;

    /**
     * Create a new {@code DatePickerElement}.
     *
     * @param locator the locator for the {@code <vaadin-date-picker>} element
     */
    public DatePickerElement(Locator locator) {
        super(locator);
    }

    /**
     * Set the value using a {@link LocalDate} formatted as ISO-8601.
     *
     * @param date the date to set
     */
    public void setValue(LocalDate date) {
        String formattedDate = date.format(DateTimeFormatter.ISO_LOCAL_DATE);
        setProperty("value", formattedDate);
    }

    /**
     * Get the current value as a {@link LocalDate}.
     *
     * @return the parsed date or {@code null} when empty
     */
    public LocalDate getValueAsLocalDate() {
        String value = getValue();
        if (value == null || value.isEmpty()) {
            return null;
        }
        return LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE);
    }

    @Override
    public Locator getAriaLabelLocator() {
        return getInputLocator();
    }

    @Override
    public Locator getFocusLocator() {
        return getInputLocator();
    }


    @Override
    public Locator getEnabledLocator() {
        return getInputLocator();
    }

    /**
     * Type {@code value} into the input and press Enter there, as a user does.
     * <p>
     * No synthetic {@code change} event is dispatched: the picker parses and
     * commits the text itself, so the web component and Flow see the events of
     * a real browser. Text the picker cannot parse (e.g. {@code "dsdds"})
     * leaves the value empty and the field invalid (bad input); an empty
     * string clears the value. Waits for the server round-trip afterwards.
     *
     * @param value the text to type, in the locale's display format (e.g.
     *              {@code dd/mm/yyyy}); an empty string clears the field
     */
    @Override
    public void setValue(String value) {
        getInputLocator().fill(value);
        getInputLocator().press("Enter");
        waitAfterAction();
    }


    /**
     * Assert that the input value equals the provided string.
     *
     * @param value formatted as in the view dd/mm/yyyy.
     */
    @Override
    public void assertValue(String value) {
        HasInputFieldElement.super.assertValue(value);
    }

    /**
     * Assert that the value equals the provided date.
     *
     * @param value expected {@link LocalDate} or {@code null} for empty
     */
    public void assertValue(LocalDate value) {
        if (value != null) {
            assertThat(getLocator()).hasJSProperty("value", value.format(DateTimeFormatter.ISO_LOCAL_DATE));
        } else {
            assertValue("");
        }
    }


    // ── Calendar ───────────────────────────────────────────────────────

    /** Open the calendar. */
    public void open() {
        setProperty("opened", true);
    }

    /** Close the calendar. */
    public void close() {
        setProperty("opened", false);
    }

    /**
     * Whether the calendar is currently open. Read without waiting.
     *
     * @return {@code true} when the calendar is open
     */
    public boolean isOpened() {
        return Boolean.TRUE.equals(getProperty("opened"));
    }

    /** Assert that the calendar is open. */
    public void assertOpened() {
        assertThat(getLocator()).hasAttribute("opened", "");
    }

    /** Assert that the calendar is closed. */
    public void assertClosed() {
        assertThat(getLocator()).not().hasAttribute("opened", "");
    }

    /**
     * Locator for the calendar, the {@code role="dialog"} element. It exists only
     * once the calendar has been opened.
     */
    public Locator getDialogLocator() {
        return getLocator().getByRole(AriaRole.DIALOG, new Locator.GetByRoleOptions().setIncludeHidden(true));
    }

    /**
     * Assert the accessible name of the calendar dialog, {@code "Calendar"} unless
     * {@code DatePickerI18n.setDialogAccessibleName(..)} changes it (Vaadin 25.3+).
     * Opens the calendar for the check when it is closed, then closes it again.
     *
     * @param name the expected accessible name, or {@code null} to assert that there is none
     */
    public void assertDialogAccessibleName(String name) {
        withCalendar(() -> {
            assertThat(getDialogLocator()).hasAccessibleName(Objects.requireNonNullElse(name, ""));
            return null;
        });
    }

    /**
     * Whether the user cannot select a date: it is outside min and max, or
     * disabled by {@code setDisabledDates(..)}, {@code setDisabledWeekdays(..)} or
     * a date metadata provider (Vaadin 25.3+), whose answer is waited for.
     * <p>
     * Opens the calendar for the read when it is closed, then closes it again;
     * an open calendar stays open, scrolled to the date.
     *
     * @param date the date to check
     * @return {@code true} when the date is disabled
     */
    public boolean isDateDisabled(LocalDate date) {
        return withCalendar(() -> showDate(date).getAttribute("disabled") != null);
    }

    /**
     * Assert that the user cannot select a date, retrying until the timeout. See
     * {@link #isDateDisabled(LocalDate)}.
     *
     * @param date the date to check
     */
    public void assertDateDisabled(LocalDate date) {
        withCalendar(() -> {
            assertThat(showDate(date)).hasAttribute("disabled", "");
            return null;
        });
    }

    /**
     * Assert that the user can select a date, retrying until the timeout. See
     * {@link #isDateDisabled(LocalDate)}.
     *
     * @param date the date to check
     */
    public void assertDateEnabled(LocalDate date) {
        withCalendar(() -> {
            assertThat(showDate(date)).not().hasAttribute("disabled", "");
            return null;
        });
    }

    /**
     * Get the part names of a date's cell: the component's own ({@code date},
     * {@code today}, {@code selected}, {@code disabled}, {@code past}, ...) and
     * those a date metadata provider adds (Vaadin 25.3+).
     * <p>
     * Opens the calendar for the read when it is closed, then closes it again.
     *
     * @param date the date to read
     * @return the part names, in the order of the {@code part} attribute
     */
    public List<String> getDateParts(LocalDate date) {
        return withCalendar(() -> List.of(showDate(date).getAttribute("part").trim().split("\\s+")));
    }

    /**
     * Assert that a date's cell has a part name, among any others, retrying until
     * the timeout. See {@link #getDateParts(LocalDate)}.
     *
     * @param date the date to check
     * @param part one part name, e.g. {@code holiday}
     */
    public void assertDateHasPart(LocalDate date, String part) {
        withCalendar(() -> {
            assertThat(showDate(date)).hasAttribute("part", wholeToken(part));
            return null;
        });
    }

    /**
     * Assert that a date's cell does not have a part name, retrying until the
     * timeout. See {@link #getDateParts(LocalDate)}.
     *
     * @param date the date to check
     * @param part one part name, e.g. {@code holiday}
     */
    public void assertDateHasNoPart(LocalDate date, String part) {
        withCalendar(() -> {
            assertThat(showDate(date)).not().hasAttribute("part", wholeToken(part));
            return null;
        });
    }

    private static Pattern wholeToken(String part) {
        // Escaped by hand: Playwright runs the pattern in JavaScript, which has no \\Q quoting.
        return Pattern.compile("(^|\\s)" + part.replaceAll("[^\\w-]", "\\\\$0") + "(\\s|$)");
    }

    /** Run {@code read} with the calendar open, and leave it as it was found. */
    private <T> T withCalendar(Supplier<T> read) {
        boolean opened = isOpened();
        if (!opened) {
            open();
        }
        assertThat(getDialogLocator()).isVisible();
        T result = read.get();
        if (!opened) {
            close();
        }
        return result;
    }

    /**
     * Scroll the open calendar to {@code date} and locate its cell. The cell has
     * no attribute holding its date, so it is found by the accessible name the
     * component gives it, in the picker's language: its own up to Vaadin 25.3, the
     * one of the button inside it since 25.4. The cell itself carries the
     * {@code disabled} attribute and the part names in every version.
     */
    private Locator showDate(LocalDate date) {
        Object name = getLocator().evaluate(SHOW_DATE_SCRIPT,
                List.of(date.getYear(), date.getMonthValue(), date.getDayOfMonth()));
        if (name == null) {
            throw new IllegalStateException("The calendar did not show " + date + " within 10 seconds");
        }
        // Every month but the focused date's is aria-hidden.
        return getDialogLocator().getByRole(AriaRole.GRIDCELL, new Locator.GetByRoleOptions()
                .setName((String) name).setExact(true).setIncludeHidden(true));
    }

    /**
     * Get the {@code DatePickerElement} whose visible label is exactly {@code label}, searching the entire page.
     * <p>
     * The label is the text of the component's own {@code label} slot, matched in
     * full and case-sensitively. An {@code aria-label} or a placeholder is not a
     * label: use {@code find(page, DatePickerElement.class).withAccessibleName(..)} or
     * {@code .withPlaceholder(..)}. No {@code .first()} is applied: two components
     * with that label fail with a strict-mode error. Same as
     * {@code find(page, DatePickerElement.class).withLabel(label)}; use
     * {@link #getByLabelContaining(Page, String)} to match part of the label.
     *
     * @param page  the Playwright page
     * @param label the full visible label
     * @return the matching {@code DatePickerElement}
     */
    public static DatePickerElement getByLabel(Page page, String label) {
        return new DatePickerElement(ElementQueries.find(page, DatePickerElement.class).withLabel(label).getLocator());
    }

    /**
     * Get the {@code DatePickerElement} whose visible label contains {@code text}, searching the entire page.
     * <p>
     * The label is matched case-insensitively as a substring; an {@code aria-label}
     * or a placeholder is not a label. No {@code .first()} is applied: several
     * matching components fail with a strict-mode error. Same as
     * {@code find(page, DatePickerElement.class).withLabelContaining(text)}.
     *
     * @param page  the Playwright page
     * @param text  part of the visible label
     * @return the matching {@code DatePickerElement}
     */
    public static DatePickerElement getByLabelContaining(Page page, String text) {
        return new DatePickerElement(ElementQueries.find(page, DatePickerElement.class).withLabelContaining(text).getLocator());
    }

    /**
     * Get the {@code DatePickerElement} whose visible label is exactly {@code label}, scoped to the given locator.
     * <p>
     * The label is the text of the component's own {@code label} slot, matched in
     * full and case-sensitively. An {@code aria-label} or a placeholder is not a
     * label: use {@code find(locator, DatePickerElement.class).withAccessibleName(..)} or
     * {@code .withPlaceholder(..)}. No {@code .first()} is applied: two components
     * with that label fail with a strict-mode error. Same as
     * {@code find(locator, DatePickerElement.class).withLabel(label)}; use
     * {@link #getByLabelContaining(Locator, String)} to match part of the label.
     *
     * @param locator the locator whose subtree is searched
     * @param label   the full visible label
     * @return the matching {@code DatePickerElement}
     */
    public static DatePickerElement getByLabel(Locator locator, String label) {
        return new DatePickerElement(ElementQueries.find(locator, DatePickerElement.class).withLabel(label).getLocator());
    }

    /**
     * Get the {@code DatePickerElement} whose visible label contains {@code text}, scoped to the given locator.
     * <p>
     * The label is matched case-insensitively as a substring; an {@code aria-label}
     * or a placeholder is not a label. No {@code .first()} is applied: several
     * matching components fail with a strict-mode error. Same as
     * {@code find(locator, DatePickerElement.class).withLabelContaining(text)}.
     *
     * @param locator the locator whose subtree is searched
     * @param text    part of the visible label
     * @return the matching {@code DatePickerElement}
     */
    public static DatePickerElement getByLabelContaining(Locator locator, String text) {
        return new DatePickerElement(ElementQueries.find(locator, DatePickerElement.class).withLabelContaining(text).getLocator());
    }

    /** {@inheritDoc} */
    @Override
    public Locator getAccessibleDescriptionLocator() {
        return getInputLocator();
    }

    // ── Lookup by id or test id ────────────────────────────────────────

    /**
     * Get a {@code DatePickerElement} by its {@code id}, searching the entire page.
     * <p>
     * A fallback for a component without a user-visible name: prefer the label or
     * text lookups when there is one. The id must match in full; two components
     * with that id fail with a strict-mode error.
     *
     * @param page the Playwright page
     * @param id   the full {@code id}
     * @return the matching {@code DatePickerElement}
     */
    public static DatePickerElement getById(Page page, String id) {
        return new DatePickerElement(IdLocator.byId(page, FIELD_TAG_NAME, id));
    }

    /**
     * Get a {@code DatePickerElement} by its {@code id}, scoped to the given locator.
     * <p>
     * A fallback for a component without a user-visible name. The id must match in
     * full; two components with that id inside the scope fail with a strict-mode
     * error.
     *
     * @param locator the locator whose subtree is searched
     * @param id      the full {@code id}
     * @return the matching {@code DatePickerElement}
     */
    public static DatePickerElement getById(Locator locator, String id) {
        return new DatePickerElement(IdLocator.byId(locator, FIELD_TAG_NAME, id));
    }

    /**
     * Get a {@code DatePickerElement} by its test id, searching the entire page.
     * <p>
     * The test id is Playwright's test id attribute, {@code data-testid} unless
     * reconfigured — the attribute Flow's {@code Component.setTestId(String)} sets.
     * A fallback for a component without a user-visible name; it must match in
     * full, and two components with that test id fail with a strict-mode error.
     *
     * @param page   the Playwright page
     * @param testId the full test id
     * @return the matching {@code DatePickerElement}
     */
    public static DatePickerElement getByTestId(Page page, String testId) {
        return new DatePickerElement(IdLocator.byTestId(page, FIELD_TAG_NAME, testId));
    }

    /**
     * Get a {@code DatePickerElement} by its test id, scoped to the given locator.
     * <p>
     * See {@link #getByTestId(Page, String)}; only components inside the scope are
     * considered.
     *
     * @param locator the locator whose subtree is searched
     * @param testId  the full test id
     * @return the matching {@code DatePickerElement}
     */
    public static DatePickerElement getByTestId(Locator locator, String testId) {
        return new DatePickerElement(IdLocator.byTestId(locator, FIELD_TAG_NAME, testId));
    }
}
