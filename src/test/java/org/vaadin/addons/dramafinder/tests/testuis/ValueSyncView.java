package org.vaadin.addons.dramafinder.tests.testuis;

import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.timepicker.TimePicker;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * Fields whose value reaches the server at different moments, each echoing the server-side
 * value in a span (issue #341).
 */
@PageTitle("Value Sync Demo")
@Route(value = "value-sync", layout = MainLayout.class)
public class ValueSyncView extends Main {

    public ValueSyncView() {
        TextField onBlur = new TextField("On blur");
        onBlur.setValueChangeMode(ValueChangeMode.ON_BLUR);
        add(onBlur, echo("on-blur-value", onBlur));

        TextField upper = new TextField("Upper case");
        upper.addValueChangeListener(e -> {
            if (e.isFromClient()) {
                upper.setValue(e.getValue().toUpperCase());
            }
        });
        add(upper);

        IntegerField amount = new IntegerField("Amount");
        Binder<Order> binder = new Binder<>(Order.class);
        binder.forField(amount).withValidator(v -> v == null || v > 10, "Must be more than 10")
                .bind(Order::getAmount, Order::setAmount);
        binder.setBean(new Order());
        Span status = new Span("-");
        status.setId("amount-status");
        binder.addStatusChangeListener(e -> status.setText(e.hasValidationErrors() ? "invalid" : "valid"));
        add(amount, status);

        TimePicker meeting = new TimePicker("Meeting time");
        Span meetingValue = new Span("-");
        meetingValue.setId("meeting-value");
        meeting.addValueChangeListener(e -> meetingValue.setText(String.valueOf(e.getValue())));
        add(meeting, meetingValue);

        IntegerField quantity = new IntegerField("Quantity");
        quantity.setValueChangeMode(ValueChangeMode.ON_BLUR);
        Span quantityValue = new Span("-");
        quantityValue.setId("quantity-value");
        quantity.addValueChangeListener(e -> quantityValue.setText(String.valueOf(e.getValue())));
        add(quantity, quantityValue);
    }

    /** Bean bound to the "Amount" field. */
    public static class Order {
        private Integer amount;

        public Integer getAmount() {
            return amount;
        }

        public void setAmount(Integer amount) {
            this.amount = amount;
        }
    }

    private static Span echo(String id, TextField field) {
        Span value = new Span("-");
        value.setId(id);
        field.addValueChangeListener(e -> value.setText(e.getValue()));
        return value;
    }
}
