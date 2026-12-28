package org.vaadin.addons.dramafinder.element;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.vaadin.addons.dramafinder.element.query.ComponentQuery;
import org.vaadin.addons.dramafinder.element.query.Findable;
import org.vaadin.addons.dramafinder.element.shared.HasStyleElement;
import org.vaadin.addons.dramafinder.element.shared.HasThemeElement;
import org.vaadin.addons.dramafinder.element.utils.IdLocator;
import org.vaadin.addons.dramafinder.element.utils.ItemLocator;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.vaadin.addons.dramafinder.element.utils.AssertionWaits.assertEventually;

/**
 * PlaywrightElement for {@code <vaadin-message-list>}.
 * <p>
 * Provides helpers to access individual messages, read their content
 * (text, user name, time) and assert message count. Messages are rendered
 * as {@code <vaadin-message>} children in light DOM with shadow-DOM parts
 * {@code name}, {@code time} and {@code message} for content access.
 */
@PlaywrightElement(MessageListElement.FIELD_TAG_NAME)
public class MessageListElement extends VaadinElement implements HasStyleElement, HasThemeElement,
        Findable<ComponentQuery<MessageListElement>> {

    public static final String FIELD_TAG_NAME = "vaadin-message-list";
    public static final String FIELD_MESSAGE_TAG_NAME = "vaadin-message";

    /**
     * Create a new {@code MessageListElement}.
     *
     * @param locator the locator for the {@code <vaadin-message-list>} element
     */
    public MessageListElement(Locator locator) {
        super(locator);
    }

    // --- Message access ---

    /**
     * Locator for all {@code <vaadin-message>} children.
     *
     * @return locator matching every message in the list
     */
    public Locator getMessages() {
        return getLocator().locator(FIELD_MESSAGE_TAG_NAME);
    }

    /**
     * Locator for a single message by index.
     *
     * @param index zero-based index
     * @return locator for the message at the given index
     */
    public Locator getMessage(int index) {
        return getMessages().nth(index);
    }

    /**
     * Locator for the first message written by the given author.
     * <p>
     * The name must match the author name exactly, so {@code "Ann"} does not
     * resolve to a message from {@code "Anna"}. Unlike the other item lookups
     * this one keeps returning the first match: a message list is expected to
     * hold several messages from the same author, so that is not an ambiguity.
     * Use {@link #getMessage(int)} to reach a later one.
     *
     * @param userName the full author name to search for
     * @return locator for the first matching message
     */
    public Locator getMessageByUserName(String userName) {
        return getMessages().filter(new Locator.FilterOptions()
                .setHas(getLocator().page().locator("[part='name']")
                        .filter(new Locator.FilterOptions()
                                .setHas(ItemLocator.exactText(getLocator().page(), userName)))))
                .first();
    }

    // --- Message content accessors ---

    /**
     * Get the text content of the message at the given index.
     * The text lives in the light DOM of {@code <vaadin-message>} and is
     * projected into the shadow-DOM default slot inside {@code [part='message']}.
     * It is read via the slot's {@code assignedNodes()} to isolate it from
     * other shadow-DOM content (avatar, name, time).
     *
     * @param index zero-based index
     * @return the message text
     */
    public String getMessageText(int index) {
        return getMessage(index).evaluate(
                "el => el.shadowRoot.querySelector('[part=\"message\"] slot')"
                        + ".assignedNodes().map(n => n.textContent).join('').trim()"
        ).toString();
    }

    /**
     * Get the user name of the message at the given index.
     *
     * @param index zero-based index
     * @return the user name
     */
    public String getMessageUserName(int index) {
        return getMessage(index).locator("[part='name']").textContent();
    }

    /**
     * Get the time of the message at the given index.
     *
     * @param index zero-based index
     * @return the time text
     */
    public String getMessageTime(int index) {
        return getMessage(index).locator("[part='time']").textContent();
    }

    // --- Assertions ---

    /**
     * Assert that the list contains exactly the expected number of messages.
     *
     * @param count expected message count
     */
    public void assertMessageCount(int count) {
        assertThat(getMessages()).hasCount(count);
    }

    /**
     * Assert that the list contains no messages.
     */
    public void assertEmpty() {
        assertMessageCount(0);
    }

    /**
     * Assert that the message at the given index has the expected text,
     * retrying until the timeout (a message just added may not be rendered yet).
     *
     * @param index    zero-based index
     * @param expected expected message text
     */
    public void assertMessageText(int index, String expected) {
        Locator message = getMessage(index);
        assertEventually(getLocator().page(), "Message " + index + " text",
                () -> message.count() == 0 ? null : getMessageText(index), expected);
    }

    /**
     * Assert that the message at the given index has the expected user name,
     * retrying until the timeout.
     *
     * @param index    zero-based index
     * @param expected expected user name
     */
    public void assertMessageUserName(int index, String expected) {
        assertThat(getMessage(index).locator("[part='name']")).hasText(expected);
    }

    /**
     * Assert that the message at the given index has the expected time,
     * retrying until the timeout.
     *
     * @param index    zero-based index
     * @param expected expected time text
     */
    public void assertMessageTime(int index, String expected) {
        assertThat(getMessage(index).locator("[part='time']")).hasText(expected);
    }

    // --- Factory methods ---

    /**
     * Get the first {@code <vaadin-message-list>} on the page.
     *
     * @param page the Playwright page
     * @return the first {@code MessageListElement}
     */
    public static MessageListElement get(Page page) {
        return new MessageListElement(page.locator(FIELD_TAG_NAME).first());
    }

    /**
     * Get the first {@code <vaadin-message-list>} within a locator scope.
     *
     * @param locator the scope to search within
     * @return the first {@code MessageListElement}
     */
    public static MessageListElement get(Locator locator) {
        return new MessageListElement(locator.locator(FIELD_TAG_NAME).first());
    }

    // ── Lookup by id or test id ────────────────────────────────────────

    /**
     * Get a {@code MessageListElement} by its {@code id}, searching the entire page.
     * <p>
     * A fallback for a component without a user-visible name: prefer the label or
     * text lookups when there is one. The id must match in full; two components
     * with that id fail with a strict-mode error.
     *
     * @param page the Playwright page
     * @param id   the full {@code id}
     * @return the matching {@code MessageListElement}
     */
    public static MessageListElement getById(Page page, String id) {
        return new MessageListElement(IdLocator.byId(page, FIELD_TAG_NAME, id));
    }

    /**
     * Get a {@code MessageListElement} by its {@code id}, scoped to the given locator.
     * <p>
     * A fallback for a component without a user-visible name. The id must match in
     * full; two components with that id inside the scope fail with a strict-mode
     * error.
     *
     * @param locator the locator whose subtree is searched
     * @param id      the full {@code id}
     * @return the matching {@code MessageListElement}
     */
    public static MessageListElement getById(Locator locator, String id) {
        return new MessageListElement(IdLocator.byId(locator, FIELD_TAG_NAME, id));
    }

    /**
     * Get a {@code MessageListElement} by its test id, searching the entire page.
     * <p>
     * The test id is Playwright's test id attribute, {@code data-testid} unless
     * reconfigured — the attribute Flow's {@code Component.setTestId(String)} sets.
     * A fallback for a component without a user-visible name; it must match in
     * full, and two components with that test id fail with a strict-mode error.
     *
     * @param page   the Playwright page
     * @param testId the full test id
     * @return the matching {@code MessageListElement}
     */
    public static MessageListElement getByTestId(Page page, String testId) {
        return new MessageListElement(IdLocator.byTestId(page, FIELD_TAG_NAME, testId));
    }

    /**
     * Get a {@code MessageListElement} by its test id, scoped to the given locator.
     * <p>
     * See {@link #getByTestId(Page, String)}; only components inside the scope are
     * considered.
     *
     * @param locator the locator whose subtree is searched
     * @param testId  the full test id
     * @return the matching {@code MessageListElement}
     */
    public static MessageListElement getByTestId(Locator locator, String testId) {
        return new MessageListElement(IdLocator.byTestId(locator, FIELD_TAG_NAME, testId));
    }
}
