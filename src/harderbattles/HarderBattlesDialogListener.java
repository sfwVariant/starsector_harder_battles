package harderbattles;

import java.awt.Color;
import java.util.List;

import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.TextPanelAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.util.Misc;

import harderbattles.HarderBattlesSpecs.Bonus;

/**
 * Rolls and stores fleet specializations when a fleet is interacted with, and
 * displays them in the pre-battle dialogue.
 *
 * <p>Specializations are rolled for <em>any</em> non-player fleet the player
 * interacts with (hostile or not), so that a non-hostile fleet the player then
 * chooses to engage still has its specializations stored and shown. The block
 * is written at most once per dialogue instance, because the game can fire
 * {@link #reportShownInteractionDialog} more than once for the same dialogue
 * (which previously appended the block a second time right below the first).
 */
public class HarderBattlesDialogListener extends com.fs.starfarer.api.campaign.BaseCampaignEventListener {

	/**
	 * The dialogue we have already written the specializations block to. Used as
	 * a guard against writing the block twice: the callback can fire repeatedly
	 * for one dialogue, and more than one listener instance may be registered,
	 * so the guard is static and shared. A new dialogue is a different instance,
	 * so it is written normally.
	 */
	private static InteractionDialogAPI lastWrittenDialog;

	public HarderBattlesDialogListener() {
		super(true);
	}

	@Override
	public void reportShownInteractionDialog(InteractionDialogAPI dialog) {
		if (dialog == null || dialog.getInteractionTarget() == null) return;
		Object target = dialog.getInteractionTarget();
		if (!(target instanceof CampaignFleetAPI)) return;
		CampaignFleetAPI fleet = (CampaignFleetAPI) target;
		if (fleet.isPlayerFleet()) return;

		// Roll and store for any fleet we interact with, regardless of hostility,
		// so engaged non-hostile fleets get specializations too and the combat
		// plugin can apply the stored set.
		MemoryAPI mem = fleet.getMemoryWithoutUpdate();
		List<Bonus> specs = HarderBattlesSpecs.deserialize(mem.getString(HarderBattlesSpecs.MEM_KEY));
		if (specs == null) {
			specs = HarderBattlesDebugSnippets.rollForced();
			mem.set(HarderBattlesSpecs.MEM_KEY, HarderBattlesSpecs.serialize(specs));
		}

		TextPanelAPI panel = dialog.getTextPanel();
		if (panel == null) return;

		// Write the block only once per dialogue instance.
		if (dialog == lastWrittenDialog) return;
		lastWrittenDialog = dialog;

		int difficulty = HarderBattlesPlugin.getDifficulty();
		panel.addPara("Fleet Specializations:", Misc.getHighlightColor());
		for (Bonus b : specs) {
			float pct = b.magnitude(difficulty);
			String sign = pct >= 0 ? "+" : "";
			panel.addPara("  " + b.flavorName + " - " + b.displayName + " " + sign + (int) Math.round(pct) + "%%", null, new Color(0, 200, 0), b.flavorName);
		}
	}
}