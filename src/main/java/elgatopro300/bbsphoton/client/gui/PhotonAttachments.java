package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.forms.entities.IEntity;
import mchorse.bbs_mod.forms.entities.StubEntity;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.ui.forms.editors.UIFormEditor;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframes;

import java.util.ArrayList;
import java.util.List;

/** The parts of the whole model a Photon form is in (its bones and its body parts) that an object of the effect can follow. */
public final class PhotonAttachments
{
    private PhotonAttachments()
    {}

    /** The entity whose keyframes are edited: the one of the form editor for an animation state, or the replay picked in the film. */
    private static IEntity entity(UIKeyframes editor)
    {
        UIFormEditor formEditor = editor.getParent(UIFormEditor.class);

        if (formEditor != null)
        {
            return formEditor.renderer.getTargetEntity();
        }

        for (UIFilmPanel panel : editor.getContext().menu.main.getChildren(UIFilmPanel.class))
        {
            IEntity entity = panel.getController().getCurrentEntity();

            if (entity != null)
            {
                return entity;
            }
        }

        return new StubEntity();
    }

    public static List<String> list(Form form, UIKeyframes editor)
    {
        return list(form, entity(editor));
    }

    public static List<String> list(Form form, IEntity entity)
    {
        List<String> attachments = new ArrayList<>(FormUtilsClient.getRenderer(FormUtils.getRoot(form)).collectMatrices(entity, 0F).keySet());

        attachments.sort(String::compareToIgnoreCase);

        return attachments;
    }
}
