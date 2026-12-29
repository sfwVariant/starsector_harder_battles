package harderbattles;

import java.awt.Color;
import java.util.List;

import com.fs.starfarer.api.Global;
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
 *
 * <p>Each interacted fleet is also marked as the "main" fleet (see
 * {@link HarderBattlesSpecs#MAIN_KEY}); the mark is <em>moved</em> to the new
 * fleet, so the last fleet whose bonuses were displayed in dialogue is always
 * the main one. The combat plugin applies the main fleet's bonuses to every
 * enemy fleet in the battle.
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

	/**
	 * The fleet most recently marked as main. The mark is moved here whenever a
	 * different fleet is interacted with, so it always matches the last fleet
	 * whose bonuses were displayed in dialogue.
	 */
	private static CampaignFleetAPI lastMarkedFleet;

	public HarderBattlesDialogListener() {
		super(false);
		Global.getSector().addTransientListener(this);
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

		// Move the main-fleet mark to this fleet: the last bonuses displayed in
		// dialogue are the ones the combat plugin applies to every enemy fleet.
		if (lastMarkedFleet != null && lastMarkedFleet != fleet) {
			lastMarkedFleet.getMemoryWithoutUpdate().unset(HarderBattlesSpecs.MAIN_KEY);
		}
		mem.set(HarderBattlesSpecs.MAIN_KEY, true);
		lastMarkedFleet = fleet;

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