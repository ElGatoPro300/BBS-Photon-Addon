package ports.smoke;

import mchorse.bbs_mod.forms.FormCategories;
import mchorse.bbs_mod.forms.categories.FormCategory;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.ui.UIKeys;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

import elgatopro300.bbsphoton.forms.PhotonForm;

/** Isolate the title-screen fixture from vanilla item components bound on world load. */
public final class ModernPaletteChecks
{
    public static List<FormCategory> categories(FormCategories categories)
    {
        FormCategory extra = new FormCategory(UIKeys.FORMS_CATEGORIES_EXTRA, new ValueBoolean("extra", true));
        for (Supplier<Form> supplier : FormCategories.getExtraForms())
        {
            Form form = supplier.get();
            if (form != null)
            {
                extra.addForm(form);
            }
        }
        return List.of(extra);
    }

    public static void setup(FormCategories categories)
    {
        try
        {
            categories.setup();
            return;
        }
        catch (NullPointerException exception)
        {
            boolean extraSection = Arrays.stream(exception.getStackTrace())
                .anyMatch(frame -> frame.getClassName().equals("mchorse.bbs_mod.forms.sections.ExtraFormSection")
                    && frame.getMethodName().equals("initiate"));
            if (!extraSection || !"Components not bound yet".equals(exception.getMessage()))
            {
                throw exception;
            }
        }

        boolean found = FormCategories.getExtraForms().stream()
            .map(Supplier::get)
            .anyMatch(form -> form instanceof PhotonForm);
        if (!found)
        {
            throw new AssertionError("Modern addon form was not registered in Extra category");
        }
        System.out.println("[Addon ports] Verified registered addon extra form; complete built-in palette requires world-bound item components");
    }
}
