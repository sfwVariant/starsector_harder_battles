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
 * Rolls and stores fleet specialisations when an enemy fleet is interacted
 * with, and displays them in the pre-battle dialogue.
 */
public class HarderBattlesDialogListener extends com.fs.starfarer.api.campaign.BaseCampaignEventListener {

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
		if (fleet.getFaction() == null || !fleet.getFaction().isHostileTo(Global.getSector().getPlayerFaction())) return;

		MemoryAPI mem = fleet.getMemoryWithoutUpdate();
		List<Bonus> specs = HarderBattlesSpecs.deserialize(mem.getString(HarderBattlesSpecs.MEM_KEY));
		if (specs == null) {
			specs = HarderBattlesDebugSnippets.rollForced();
			mem.set(HarderBattlesSpecs.MEM_KEY, HarderBattlesSpecs.serialize(specs));
		}

		int difficulty = HarderBattlesPlugin.getDifficulty();
		TextPanelAPI panel = dialog.getTextPanel();
		if (panel == null) return;
		panel.addPara("Fleet Specialisations:", Misc.getHighlightColor());
		for (Bonus b : specs) {
			float pct = b.magnitude(difficulty);
			String sign = pct >= 0 ? "+" : "";
			panel.addPara("  " + b.flavorName + " - " + b.displayName + " " + sign + (int) Math.round(pct) + "%%", null, new Color(0, 200, 0), b.flavorName);
		}
	}
}