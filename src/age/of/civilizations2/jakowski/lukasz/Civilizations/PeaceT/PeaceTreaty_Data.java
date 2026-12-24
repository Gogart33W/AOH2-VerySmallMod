/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  age.of.civilizations2.jakowski.lukasz.CFG
 *  age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.PeaceTreaty_Civs
 *  age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.PeaceTreaty_Demands
 *  age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.PeaceTreaty_DrawData
 *  age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.PeaceTreaty_GameData
 *  age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.Vassal.PeaceTreaty_ReleaseableVassals
 *  age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.Vassal.PeaceTreaty_ReleaseableVassals_TakeConrol
 *  age.of.civilizations2.jakowski.lukasz.GameValues.GameValues
 *  age.of.civilizations2.jakowski.lukasz.MapA.Distance
 */
package age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT;

import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.PeaceTreaty_Civs;
import age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.PeaceTreaty_Demands;
import age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.PeaceTreaty_DrawData;
import age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.PeaceTreaty_GameData;
import age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.Vassal.PeaceTreaty_ReleaseableVassals;
import age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.Vassal.PeaceTreaty_ReleaseableVassals_TakeConrol;
import age.of.civilizations2.jakowski.lukasz.GameValues.GameValues;
import age.of.civilizations2.jakowski.lukasz.MapA.Distance;
import age.of.civilizations2.jakowski.lukasz.Menus.Empire.AIGoalManager;
import age.of.civilizations2.jakowski.lukasz.Menus.Empire.EmpireStabilityManager;
import java.util.ArrayList;
import java.util.List;

public class PeaceTreaty_Data {
    public PeaceTreaty_GameData peaceTreatyGD = new PeaceTreaty_GameData();
    public List<PeaceTreaty_DrawData> drawProvOwners = new ArrayList<PeaceTreaty_DrawData>();
    public List<Integer> provsLeftToTake = new ArrayList<Integer>();
    public int iProvsLeftToTakeSize = 0;
    public boolean scoreCountDefenders = false;
    public int brushCivID = -1;
    public int playerTurnID = 0;
    public int iLastTakenID = -1;
    /** Провінції/вимоги, які гравець відхилив у цьому договорі — ШІ більше не може їх вимагати. */
    public final java.util.Set<Integer> vetoedProvs = new java.util.HashSet<Integer>();
    public final java.util.Set<String> vetoedDemands = new java.util.HashSet<String>();
    public static final float VASSALIZE_COST = 0.4f;
    public static final float WAR_REPARATIONS_COST = 0.1f;

    public PeaceTreaty_Data() {
    }

    public PeaceTreaty_Data(PeaceTreaty_GameData nPeaceTreaty) {
        this.peaceTreatyGD = nPeaceTreaty;
        this.brushCivID = CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId();
        this.playerTurnID = CFG.PLAYER_TURN_ID;
        this.prepareProvinceData(false);
        this.prepareDemansVassalsData();
    }

    public PeaceTreaty_Data(int iWarID, boolean scoreCountDefenders) {
        int i;
        ArrayList<Boolean> addDefender = new ArrayList<Boolean>();
        ArrayList<Boolean> addAggressor = new ArrayList<Boolean>();
        for (i = 0; i < CFG.core.getWar(iWarID).getDefendersSize(); ++i) {
            addDefender.add(true);
        }
        for (i = 0; i < CFG.core.getWar(iWarID).getAggressorsSize(); ++i) {
            addAggressor.add(true);
        }
        this.initPeaceTreatyData(iWarID, addDefender, addAggressor, scoreCountDefenders);
    }

    public PeaceTreaty_Data(int iWarID, List<Boolean> addDefender, List<Boolean> addAggressor, boolean scoreCountDefenders) {
        this.initPeaceTreatyData(iWarID, addDefender, addAggressor, scoreCountDefenders);
    }

    private int aiSideFilter = 0;

    public final void AIUseVictoryPoints(boolean defendersSide) {
        this.aiSideFilter = defendersSide ? 1 : -1;
        try {
            this.AIUseVictoryPoints();
        } finally {
            this.aiSideFilter = 0;
        }
    }

    public final void AIUseVictoryPoints() {
        try {
            if (this.iProvsLeftToTakeSize > 0) {
                int i;
                int iBestCivID = -1;
                int tBestPoints = -1;
                if (this.aiSideFilter >= 0) {
                for (i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i) {
                    try {
                        int dCiv = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID;
                        if (dCiv <= 0 || CFG.core.getCiv(dCiv).getIsPlayer()) continue;
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iVictoryPointsLeft > tBestPoints) {
                            iBestCivID = dCiv;
                            tBestPoints = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iVictoryPointsLeft;
                            continue;
                        }
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iVictoryPointsLeft != tBestPoints || CFG.oR.nextInt(100) >= 50) continue;
                        iBestCivID = dCiv;
                        tBestPoints = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iVictoryPointsLeft;
                        continue;
                    }
                    catch (Exception ex) {
                        CFG.exceptionStack((Throwable)ex);
                    }
                }
                }
                if (this.aiSideFilter <= 0) {
                for (i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i) {
                    try {
                        int aCiv = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID;
                        if (aCiv <= 0 || CFG.core.getCiv(aCiv).getIsPlayer()) continue;
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iVictoryPointsLeft > tBestPoints) {
                            iBestCivID = aCiv;
                            tBestPoints = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iVictoryPointsLeft;
                            continue;
                        }
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iVictoryPointsLeft != tBestPoints || CFG.oR.nextInt(100) >= 50) continue;
                        iBestCivID = aCiv;
                        tBestPoints = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iVictoryPointsLeft;
                        continue;
                    }
                    catch (Exception ex) {
                        CFG.exceptionStack((Throwable)ex);
                    }
                }
                }
                if (iBestCivID > 0 && tBestPoints > 0 && !CFG.core.getCiv(iBestCivID).getIsPlayer()) {
                    this.AI_UseVictoryPoints_CivID(iBestCivID, tBestPoints);
                }
            }
        }
        catch (StackOverflowError stackOverflowError) {
        }
        catch (Exception exception) {
            // empty catch block
        }
    }

    public final void AI_UseVictoryPoints_CivID_TakeVassal(int nCivID, int pointsLeft, boolean clearPoints) {
        block19: {
            try {
                int i;
                int o;
                int i2;
                ArrayList<Integer> canVassalizeCivs = new ArrayList<Integer>();
                boolean doneCheck = false;
                for (i2 = 0; i2 < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i2) {
                    try {
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).iCivID != nCivID) continue;
                        for (o = 0; o < this.peaceTreatyGD.civsDemandsAggressors.size(); ++o) {
                            if (this.vetoedDemands.contains("V:" + ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)o)).iCivID) || ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)o)).iWillBecomeVassalOfCivID >= 0 || this.getVassalization_Cost(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)o)).iCivID) > pointsLeft) continue;
                            canVassalizeCivs.add(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)o)).iCivID);
                        }
                        doneCheck = true;
                        break;
                    }
                    catch (Exception ex) {
                        CFG.exceptionStack((Throwable)ex);
                    }
                }
                if (!doneCheck) {
                    try {
                        for (i2 = 0; i2 < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i2) {
                            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).iCivID != nCivID) continue;
                            for (o = 0; o < this.peaceTreatyGD.civsDemandsDefenders.size(); ++o) {
                                if (this.vetoedDemands.contains("V:" + ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)o)).iCivID) || ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)o)).iWillBecomeVassalOfCivID >= 0 || this.getVassalization_Cost(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)o)).iCivID) > pointsLeft) continue;
                                canVassalizeCivs.add(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)o)).iCivID);
                            }
                            doneCheck = true;
                            break;
                        }
                    }
                    catch (Exception ex) {
                        CFG.exceptionStack((Throwable)ex);
                    }
                }
                if (!canVassalizeCivs.isEmpty()) {
                    this.takeVassalize((Integer)canVassalizeCivs.get(CFG.oR.nextInt(canVassalizeCivs.size())), nCivID, nCivID);
                    this.AIUseVictoryPoints();
                    return;
                }
                if (!clearPoints) break block19;
                for (i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i) {
                    try {
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID != nCivID) continue;
                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iVictoryPointsLeft = 0;
                        this.AIUseVictoryPoints();
                        return;
                    }
                    catch (Exception ex) {
                        CFG.exceptionStack((Throwable)ex);
                    }
                }
                for (i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i) {
                    try {
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID != nCivID) continue;
                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iVictoryPointsLeft = 0;
                        this.AIUseVictoryPoints();
                        return;
                    }
                    catch (Exception ex) {
                        CFG.exceptionStack((Throwable)ex);
                    }
                }
            }
            catch (Exception ex) {
                CFG.exceptionStack((Throwable)ex);
            }
        }
    }

    public final void AI_UseVictoryPoints_CivID(int nCivID, int pointsLeft) {
        try {
            int i;
            int capacity = EmpireStabilityManager.getGovernanceCapacity(nCivID);
            int projectedProvs = 0;
            for (int p = 0; p < this.drawProvOwners.size(); ++p) {
                if (this.drawProvOwners.get(p).iCivID == nCivID && CFG.core.getProv(p) != null && !CFG.core.getProv(p).getSeaProv() && CFG.core.getProv(p).getWastelandLvl() < 0) {
                    projectedProvs++;
                }
            }
            if (projectedProvs == 0 && nCivID > 0 && nCivID < CFG.core.getCivsSize()) {
                projectedProvs = CFG.core.getCiv(nCivID).getNumOfProvs();
            }

            // Якщо ШІ вже досяг або перевищив ліміт управління — спершу намагається створити васала ("на здачу")
            if (projectedProvs >= capacity) {
                int vpBefore = this.getCivVictoryPointsLeft(nCivID);
                this.AI_UseVictoryPoints_CivID_TakeVassal(nCivID, pointsLeft, false);
                if (this.getCivVictoryPointsLeft(nCivID) < vpBefore) {
                    return;
                }
            }

            // Якщо держава входить до Визвольного пакту — насамперед визволяє васалів і повертає втрачені ядра
            int alID = CFG.core.getCiv(nCivID).getAlliance();
            if (alID > 0 && !EmpireStabilityManager.wildChaosMode) {
                age.of.civilizations2.jakowski.lukasz.Menus.Empire.AllianceManager.FactionData fd =
                        age.of.civilizations2.jakowski.lukasz.Menus.Empire.AllianceManager.getFactionData(alID);
                if (fd != null && fd.goal == age.of.civilizations2.jakowski.lukasz.Menus.Empire.AllianceManager.FactionGoal.LIBERATION_BLOC) {
                    if (this.tryReleaseConqueredVassal(nCivID, pointsLeft)) {
                        this.AIUseVictoryPoints();
                        return;
                    }
                    if (this.tryReturnThirdPartyCore(nCivID, pointsLeft)) {
                        this.AIUseVictoryPoints();
                        return;
                    }
                }
            }
            boolean hardCapReached = projectedProvs >= (int)(capacity * 1.10f);
            AIGoalManager.AIGoal aiGoal = AIGoalManager.getGoal(nCivID);
            boolean hasSpecificTargets = (aiGoal != null && !aiGoal.targetProvIDs.isEmpty()
                    && (aiGoal.goalType == AIGoalManager.GoalType.FORM_CIVILIZATION || aiGoal.goalType == AIGoalManager.GoalType.CONQUER_CLAIMS));
            boolean peacefulGoal = (aiGoal != null
                    && (aiGoal.goalType == AIGoalManager.GoalType.DEVELOP_ECONOMY || aiGoal.goalType == AIGoalManager.GoalType.BUILD_ALLIANCE));

            // Якщо у ШІ є конкретні цілі (напр. формування держави чи претензії), перевіряємо, чи лишились вони в договорі
            boolean anyGoalTargetLeft = false;
            if (hasSpecificTargets) {
                for (int i2 = 0; i2 < this.iProvsLeftToTakeSize; ++i2) {
                    int pID = this.provsLeftToTake.get(i2);
                    if (pointsLeft >= this.drawProvOwners.get(pID).iProvinceValue && aiGoal.targetProvIDs.contains(pID)) {
                        anyGoalTargetLeft = true;
                        break;
                    }
                }
            }

            ArrayList<Float> lScores = new ArrayList<Float>();
            ArrayList<Boolean> lNeigh = new ArrayList<Boolean>();
            ArrayList<Integer> toTake = new ArrayList<Integer>();
            boolean canTakeNieghProvince = false;
            float maxDistance = 1.0E-4f;
            int capitalProv = CFG.core.getCiv(nCivID).getCapitalProvID();

            boolean hasAnyLandBorderCandidate = false;
            boolean civHasPort = false;
            for (int ownI = 0; ownI < CFG.core.getCiv(nCivID).getNumOfProvs(); ownI++) {
                int op = CFG.core.getCiv(nCivID).getProvID(ownI);
                if (op >= 0 && CFG.core.getProv(op) != null && CFG.core.getProv(op).getNeighSeaProvincesSize() > 0) {
                    civHasPort = true;
                    break;
                }
            }
            for (int i2 = 0; i2 < this.iProvsLeftToTakeSize; ++i2) {
                int pID = this.provsLeftToTake.get(i2);
                if (pID < 0 || pID >= this.drawProvOwners.size() || CFG.core.getProv(pID) == null) continue;
                if (pointsLeft < this.drawProvOwners.get(pID).iProvinceValue) continue;
                int tOwner = CFG.core.getProv(pID).getTrueOwnerOfProv();
                if (!this.isOpposingSide(nCivID, tOwner)) continue;
                int nSize = CFG.core.getProv(pID).getNeighProvincesSize();
                for (int j = 0; j < nSize; j++) {
                    int nID = CFG.core.getProv(pID).getNeighProvinces(j);
                    if (nID >= 0 && nID < this.drawProvOwners.size() && CFG.core.getProv(nID) != null
                            && !CFG.core.getProv(nID).getSeaProv() && CFG.core.getProv(nID).getWastelandLvl() < 0
                            && this.drawProvOwners.get(nID).iCivID == nCivID) {
                        hasAnyLandBorderCandidate = true;
                        break;
                    }
                }
                if (hasAnyLandBorderCandidate) break;
            }

            for (int i2 = 0; i2 < this.iProvsLeftToTakeSize; ++i2) {
                int pID = this.provsLeftToTake.get(i2);
                if (pID < 0 || pID >= this.drawProvOwners.size() || CFG.core.getProv(pID) == null) continue;
                if (pointsLeft < this.drawProvOwners.get(pID).iProvinceValue) continue;

                int tOwner = CFG.core.getProv(pID).getTrueOwnerOfProv();
                if (!this.isOpposingSide(nCivID, tOwner)) continue;
                if (this.vetoedProvs.contains(pID)) continue;

                boolean isTrueOwner = (tOwner == nCivID);
                boolean hasCore = (CFG.core.getProv(pID).getCores() != null && CFG.core.getProv(pID).getCores().getHaveACore(nCivID));
                boolean isGoalTarget = (hasSpecificTargets && aiGoal.targetProvIDs.contains(pID));
                boolean isOccupied = CFG.core.getProv(pID).isOccupied();

                if (hardCapReached && !isTrueOwner && !hasCore && !isGoalTarget) {
                    continue;
                }
                if (peacefulGoal && !isTrueOwner && !hasCore) {
                    continue;
                }
                boolean wildMode = EmpireStabilityManager.wildChaosMode;
                if (hasSpecificTargets && !anyGoalTargetLeft && !isTrueOwner && !hasCore
                        && (!wildMode || aiGoal.personality != AIGoalManager.Personality.EXPANSIONIST)) {
                    continue;
                }
                if (!wildMode && !hasSpecificTargets && !isTrueOwner && !hasCore) {
                    int maxBorderTake = Math.max(2, Math.min(6, CFG.core.getCiv(nCivID).getNumOfProvs() / 4));
                    if (this.getDemandedProvsCount(nCivID) >= maxBorderTake) {
                        continue;
                    }
                }
                if (!isOccupied && !isGoalTarget && !hasCore && !isTrueOwner) {
                    continue;
                }

                float dist = (capitalProv >= 0 && pID >= 0) ? Distance.getDistanceFromCapital(capitalProv, pID) : 1.0f;
                maxDistance = Math.max(maxDistance, dist);

                int landBordersOwn = 0;
                boolean touchesLastTakenConfirmed = false;
                int neighSize = CFG.core.getProv(pID).getNeighProvincesSize();

                for (int j = 0; j < neighSize; ++j) {
                    int nID = CFG.core.getProv(pID).getNeighProvinces(j);
                    if (nID < 0 || CFG.core.getProv(nID).getWastelandLvl() >= 0 || CFG.core.getProv(nID).getSeaProv()) continue;
                    if (this.drawProvOwners.get(nID).iCivID == nCivID) {
                        landBordersOwn++;
                        if (this.iLastTakenID >= 0 && nID == this.iLastTakenID) {
                            touchesLastTakenConfirmed = true;
                        }
                    }
                }

                // Суворий анти-бордер-гор: якщо є сухопутний фронт, не стрибаємо через чужі землі (навіть заради ядра чи мети)
                if (landBordersOwn == 0 && hasAnyLandBorderCandidate) {
                    continue;
                }

                if (landBordersOwn > 0) {
                    float baseMod = isGoalTarget ? 18.0f : (isTrueOwner ? 12.0f : (hasCore ? 9.0f : 5.5f));
                    float compactnessBonus = (landBordersOwn >= 3 ? 5.5f : (landBordersOwn == 2 ? 2.8f : 0.4f));
                    if (touchesLastTakenConfirmed) {
                        compactnessBonus += 1.5f;
                    }
                    if (isOccupied) {
                        compactnessBonus += 4.0f;
                    }
                    lScores.add(Float.valueOf(this.AI_UseVictoryPoints_CivID_Score(nCivID, pID, baseMod + compactnessBonus)));
                    lNeigh.add(true);
                    toTake.add(pID);
                    canTakeNieghProvince = true;
                    continue;
                }

                // Морське сполучення дозволене ЛИШЕ якщо немає сухопутного фронту, є порт і провінція окупована
                boolean sharesSeaWithCiv = false;
                if (civHasPort && projectedProvs < (int)(capacity * 0.85f) && CFG.core.getProv(pID).getNeighSeaProvincesSize() > 0 && isOccupied) {
                    int seaSize = CFG.core.getProv(pID).getNeighSeaProvincesSize();
                    for (int s = 0; s < seaSize; s++) {
                        int seaID = CFG.core.getProv(pID).getNeighSeaProvinces(s);
                        if (seaID >= 0) {
                            int seaLandNeighs = CFG.core.getProv(seaID).getNeighProvincesSize();
                            for (int sl = 0; sl < seaLandNeighs; sl++) {
                                int slProvID = CFG.core.getProv(seaID).getNeighProvinces(sl);
                                if (slProvID >= 0 && this.drawProvOwners.get(slProvID).iCivID == nCivID) {
                                    sharesSeaWithCiv = true;
                                    break;
                                }
                            }
                        }
                        if (sharesSeaWithCiv) break;
                    }
                }

                if (sharesSeaWithCiv) {
                    lScores.add(Float.valueOf(this.AI_UseVictoryPoints_CivID_Score(nCivID, pID, isGoalTarget ? 6.0f : 1.5f)));
                    lNeigh.add(true);
                    toTake.add(pID);
                    canTakeNieghProvince = true;
                    continue;
                }

                // Ізольовані внутрішні анклави без сухопутного кордону заборонені!
                lScores.add(Float.valueOf(0.001f));
                lNeigh.add(false);
                toTake.add(pID);
            }

            if (lNeigh.isEmpty() || toTake.isEmpty() || !canTakeNieghProvince) {
                if (!EmpireStabilityManager.wildChaosMode) {
                    if (this.tryReturnThirdPartyCore(nCivID, pointsLeft)) {
                        this.AIUseVictoryPoints();
                        return;
                    }
                    if (this.tryReleaseConqueredVassal(nCivID, pointsLeft)) {
                        this.AIUseVictoryPoints();
                        return;
                    }
                    if (this.tryTakeWarReparations(nCivID, pointsLeft)) {
                        this.AIUseVictoryPoints();
                        return;
                    }
                }
                this.AI_UseVictoryPoints_CivID_TakeVassal(nCivID, pointsLeft, true);
                return;
            }

            // Distance weighting: scale all candidates including index 0
            for (i = lScores.size() - 1; i >= 0; --i) {
                float distFactor = 1.0f;
                if (maxDistance > 1.0f && capitalProv >= 0) {
                    float dist = Distance.getDistanceFromCapital(capitalProv, toTake.get(i));
                    distFactor = 0.75f + 0.25f * (1.0f - dist / maxDistance);
                }
                float lastTakenPen = (this.iLastTakenID == toTake.get(i)) ? 0.05f : 1.0f;
                lScores.set(i, Float.valueOf(lScores.get(i).floatValue() * distFactor * lastTakenPen));
            }

            // Find best candidate
            int tBest = 0;
            for (i = lScores.size() - 1; i > 0; --i) {
                if (lScores.get(tBest).floatValue() < lScores.get(i).floatValue()) {
                    tBest = i;
                }
            }

            if (lNeigh.get(tBest).booleanValue()) {
                if (!this.takeProvince(toTake.get(tBest), nCivID, nCivID)) {
                    for (i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i) {
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(i)).iCivID != nCivID) continue;
                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(i)).iVictoryPointsLeft = 0;
                        this.AIUseVictoryPoints();
                        return;
                    }
                    for (i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i) {
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(i)).iCivID != nCivID) continue;
                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(i)).iVictoryPointsLeft = 0;
                        this.AIUseVictoryPoints();
                        return;
                    }
                }
            } else {
                // Do not grab disconnected enclaves - prefer vassalization
                this.AI_UseVictoryPoints_CivID_TakeVassal(nCivID, pointsLeft, true);
                return;
            }
        }
        catch (Exception ex) {
            CFG.exceptionStack(ex);
        }
    }

    public final float AI_UseVictoryPoints_CivID_Score(int nCivID, int nProvinceID, float modifier) {
        int neigh_OwnProvinces = 0;
        int neigh_OtherCivsProvinces = 0;
        int enclosedEnemyPockets = 0;
        try {
            for (int i = 0; i < CFG.core.getProv(nProvinceID).getNeighProvincesSize(); ++i) {
                int neighID = CFG.core.getProv(nProvinceID).getNeighProvinces(i);
                if (neighID < 0 || CFG.core.getProv(neighID).getWastelandLvl() >= 0 || CFG.core.getProv(neighID).getCivId() <= 0) continue;
                if (this.drawProvOwners.get(neighID).iCivID == nCivID) {
                    ++neigh_OwnProvinces;
                    continue;
                }
                ++neigh_OtherCivsProvinces;

                // Anti-hole pocket detection
                int otherNeighOwn = 0;
                int otherNeighTotal = 0;
                for (int k = 0; k < CFG.core.getProv(neighID).getNeighProvincesSize(); ++k) {
                    int onID = CFG.core.getProv(neighID).getNeighProvinces(k);
                    if (onID < 0 || CFG.core.getProv(onID).getWastelandLvl() >= 0 || CFG.core.getProv(onID).getSeaProv()) continue;
                    otherNeighTotal++;
                    if (this.drawProvOwners.get(onID).iCivID == nCivID || onID == nProvinceID) {
                        otherNeighOwn++;
                    }
                }
                if (otherNeighTotal > 1 && (float)otherNeighOwn / (float)otherNeighTotal >= 0.70f) {
                    enclosedEnemyPockets++;
                }
            }
            if (CFG.core.getProv(nProvinceID).getNeighSeaProvincesSize() > 0) {
                ++neigh_OwnProvinces;
            }
            neigh_OtherCivsProvinces = Math.max(1, neigh_OtherCivsProvinces);
        }
        catch (Exception ex) {
            CFG.exceptionStack(ex);
        }

        float cohesionRatio = (float)neigh_OwnProvinces / (float)(neigh_OwnProvinces + neigh_OtherCivsProvinces);
        float popFactor = (float)CFG.core.getProv(nProvinceID).getPop().getPops() / (float)Math.max(1, CFG.core.getGameScenars().getScenario_StartingPopulation());
        float ecoFactor = (float)CFG.core.getProv(nProvinceID).getEco() / (float)Math.max(1, CFG.core.getGameScenars().getScenario_StartingEconomy());
        float devFactor = CFG.core.getProv(nProvinceID).getDeveLvl();

        float baseScore = modifier
             + ((float)neigh_OwnProvinces * (modifier * 0.25f))
             + (modifier * cohesionRatio * 1.8f)
             + ((float)enclosedEnemyPockets * 4.5f)
             + (0.125f * popFactor)
             + (0.05f * ecoFactor)
             + (0.0075f * devFactor);

        // Штраф за "проколювання" ворога наскрізь (коли провінція торкається лише 1 нашої, але 3+ чужих)
        if (neigh_OwnProvinces == 1 && neigh_OtherCivsProvinces >= 3) {
            baseScore *= 0.35f;
        }
        // Столицю ворога беремо в останню чергу, щоб не лишати дірок довкола неї
        if (CFG.core.getProv(nProvinceID).isCapital()) {
            baseScore *= 0.60f;
        }
        return baseScore;
    }

    public final void addProvincesLeftToTake(int nProvinceID) {
        for (int i = 0; i < this.iProvsLeftToTakeSize; ++i) {
            if (this.provsLeftToTake.get(i) != nProvinceID) continue;
            return;
        }
        this.provsLeftToTake.add(nProvinceID);
        this.iProvsLeftToTakeSize = this.provsLeftToTake.size();
    }

    public final void removeProvincesLeftToTake(int nProvinceID) {
        for (int i = 0; i < this.iProvsLeftToTakeSize; ++i) {
            if (this.provsLeftToTake.get(i) != nProvinceID) continue;
            this.provsLeftToTake.remove(i);
            this.iProvsLeftToTakeSize = this.provsLeftToTake.size();
            return;
        }
    }

    public static volatile boolean lastTreatyExpandedAlliance = false;

    private final void initPeaceTreatyData(int iWarID, List<Boolean> addDefender, List<Boolean> addAggressor, boolean scoreCountDefenders) {
        try {
            lastTreatyExpandedAlliance = false;
            // Заборона сепаратного миру для ШІ (і для блоків альянсів/васалів):
            // 1) Якщо договір ініціює ШІ (поза відкритим меню миру гравця) — включаються ВСІ учасники обох сторін війни.
            // 2) Якщо переговори відкриває гравець — усередині альянсів/сюзеренів+васалів теж включається весь блок.
            try {
                if (CFG.core != null && CFG.core.getWar(iWarID) != null && !CFG.core.getWar(iWarID).rebelsWar) {
                    int defSize = CFG.core.getWar(iWarID).getDefendersSize();
                    int aggSize = CFG.core.getWar(iWarID).getAggressorsSize();
                    boolean isAIGenerated = (CFG.menus == null || !CFG.menus.getInGame_PeaceTreaty());

                    if (isAIGenerated) {
                        for (int j = 0; j < defSize && j < addDefender.size(); j++) {
                            if (!addDefender.get(j)) {
                                addDefender.set(j, Boolean.TRUE);
                                lastTreatyExpandedAlliance = true;
                            }
                        }
                        for (int j = 0; j < aggSize && j < addAggressor.size(); j++) {
                            if (!addAggressor.get(j)) {
                                addAggressor.set(j, Boolean.TRUE);
                                lastTreatyExpandedAlliance = true;
                            }
                        }
                    } else {
                        java.util.HashSet<Integer> defAlliances = new java.util.HashSet<Integer>();
                        java.util.HashSet<Integer> defLords = new java.util.HashSet<Integer>();
                        for (int j = 0; j < defSize && j < addDefender.size(); j++) {
                            if (addDefender.get(j)) {
                                int cID = CFG.core.getWar(iWarID).getDefenderID(j).getCivID();
                                if (cID > 0 && cID < CFG.core.getCivsSize() && CFG.core.getCiv(cID) != null) {
                                    int alID = CFG.core.getCiv(cID).getAlliance();
                                    if (alID > 0) defAlliances.add(alID);
                                    int lord = CFG.core.getCiv(cID).getPuppetOfCiv();
                                    defLords.add(lord > 0 ? lord : cID);
                                    defLords.add(cID);
                                }
                            }
                        }
                        for (int j = 0; j < defSize && j < addDefender.size(); j++) {
                            if (!addDefender.get(j)) {
                                int cID = CFG.core.getWar(iWarID).getDefenderID(j).getCivID();
                                if (cID > 0 && cID < CFG.core.getCivsSize() && CFG.core.getCiv(cID) != null) {
                                    int alID = CFG.core.getCiv(cID).getAlliance();
                                    int lord = CFG.core.getCiv(cID).getPuppetOfCiv();
                                    int lordAl = (lord > 0 && lord < CFG.core.getCivsSize() && CFG.core.getCiv(lord) != null)
                                            ? CFG.core.getCiv(lord).getAlliance() : 0;
                                    if ((alID > 0 && defAlliances.contains(alID))
                                            || (lordAl > 0 && defAlliances.contains(lordAl))
                                            || defLords.contains(cID)
                                            || (lord > 0 && defLords.contains(lord))) {
                                        addDefender.set(j, Boolean.TRUE);
                                        lastTreatyExpandedAlliance = true;
                                    }
                                }
                            }
                        }

                        java.util.HashSet<Integer> aggAlliances = new java.util.HashSet<Integer>();
                        java.util.HashSet<Integer> aggLords = new java.util.HashSet<Integer>();
                        for (int j = 0; j < aggSize && j < addAggressor.size(); j++) {
                            if (addAggressor.get(j)) {
                                int cID = CFG.core.getWar(iWarID).getAggressorID(j).getCivID();
                                if (cID > 0 && cID < CFG.core.getCivsSize() && CFG.core.getCiv(cID) != null) {
                                    int alID = CFG.core.getCiv(cID).getAlliance();
                                    if (alID > 0) aggAlliances.add(alID);
                                    int lord = CFG.core.getCiv(cID).getPuppetOfCiv();
                                    aggLords.add(lord > 0 ? lord : cID);
                                    aggLords.add(cID);
                                }
                            }
                        }
                        for (int j = 0; j < aggSize && j < addAggressor.size(); j++) {
                            if (!addAggressor.get(j)) {
                                int cID = CFG.core.getWar(iWarID).getAggressorID(j).getCivID();
                                if (cID > 0 && cID < CFG.core.getCivsSize() && CFG.core.getCiv(cID) != null) {
                                    int alID = CFG.core.getCiv(cID).getAlliance();
                                    int lord = CFG.core.getCiv(cID).getPuppetOfCiv();
                                    int lordAl = (lord > 0 && lord < CFG.core.getCivsSize() && CFG.core.getCiv(lord) != null)
                                            ? CFG.core.getCiv(lord).getAlliance() : 0;
                                    if ((alID > 0 && aggAlliances.contains(alID))
                                            || (lordAl > 0 && aggAlliances.contains(lordAl))
                                            || aggLords.contains(cID)
                                            || (lord > 0 && aggLords.contains(lord))) {
                                        addAggressor.set(j, Boolean.TRUE);
                                        lastTreatyExpandedAlliance = true;
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (Exception ignored) {
            }

            this.peaceTreatyGD.iWarID = iWarID;
            this.peaceTreatyGD.WAR_TAG = CFG.core.getWar((int)iWarID).WAR_TAG;
            this.scoreCountDefenders = scoreCountDefenders;
            if (CFG.core.getWar((int)iWarID).rebelsWar) {
                int i;
                for (i = 0; i < CFG.core.getWar(iWarID).getDefendersSize(); ++i) {
                    try {
                        if (!addDefender.get(i).booleanValue()) continue;
                        this.peaceTreatyGD.civsDataDefenders.add(CFG.core.getWar(iWarID).getDefenders_ProvincesLost(i, addDefender, addAggressor));
                        if (CFG.core.getWar(iWarID).getWarScore_DefendersInProvinceValue_OnlyPositive(i, addDefender, addAggressor) > 0 && i == 0) {
                            this.peaceTreatyGD.civsDemandsDefenders.add(new PeaceTreaty_Demands(CFG.core.getWar(iWarID).getDefenderID(i).getCivID(), 99999));
                            continue;
                        }
                        this.peaceTreatyGD.civsDemandsDefenders.add(new PeaceTreaty_Demands(CFG.core.getWar(iWarID).getDefenderID(i).getCivID(), 0));
                        continue;
                    }
                    catch (Exception ex) {
                        CFG.exceptionStack((Throwable)ex);
                    }
                }
                for (i = 0; i < CFG.core.getWar(iWarID).getAggressorsSize(); ++i) {
                    try {
                        if (!addAggressor.get(i).booleanValue()) continue;
                        this.peaceTreatyGD.civsDataAggressors.add(CFG.core.getWar(iWarID).getAggressors_ProvincesLost(i, addDefender, addAggressor));
                        if (CFG.core.getWar(iWarID).getWarScore_AggressorsInProvinceValue_OnlyPositive(i, addDefender, addAggressor) > 0 && i == 0) {
                            this.peaceTreatyGD.civsDemandsAggressors.add(new PeaceTreaty_Demands(CFG.core.getWar(iWarID).getAggressorID(i).getCivID(), 99999));
                            continue;
                        }
                        this.peaceTreatyGD.civsDemandsAggressors.add(new PeaceTreaty_Demands(CFG.core.getWar(iWarID).getAggressorID(i).getCivID(), 0));
                        continue;
                    }
                    catch (Exception ex) {
                        CFG.exceptionStack((Throwable)ex);
                    }
                }
            } else {
                int i;
                for (i = 0; i < CFG.core.getWar(iWarID).getDefendersSize(); ++i) {
                    try {
                        if (!addDefender.get(i).booleanValue()) continue;
                        this.peaceTreatyGD.civsDataDefenders.add(CFG.core.getWar(iWarID).getDefenders_ProvincesLost(i, addDefender, addAggressor));
                        this.peaceTreatyGD.civsDemandsDefenders.add(new PeaceTreaty_Demands(CFG.core.getWar(iWarID).getDefenderID(i).getCivID(), CFG.core.getWar(iWarID).getWarScore_DefendersInProvinceValue_OnlyPositive(i, addDefender, addAggressor)));
                        continue;
                    }
                    catch (Exception ex) {
                        CFG.exceptionStack((Throwable)ex);
                    }
                }
                for (i = 0; i < CFG.core.getWar(iWarID).getAggressorsSize(); ++i) {
                    try {
                        if (!addAggressor.get(i).booleanValue()) continue;
                        this.peaceTreatyGD.civsDataAggressors.add(CFG.core.getWar(iWarID).getAggressors_ProvincesLost(i, addDefender, addAggressor));
                        this.peaceTreatyGD.civsDemandsAggressors.add(new PeaceTreaty_Demands(CFG.core.getWar(iWarID).getAggressorID(i).getCivID(), CFG.core.getWar(iWarID).getWarScore_AggressorsInProvinceValue_OnlyPositive(i, addDefender, addAggressor)));
                        continue;
                    }
                    catch (Exception ex) {
                        CFG.exceptionStack((Throwable)ex);
                    }
                }
            }
            this.redistributePointsToLords();
            this.brushCivID = CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId();
            this.playerTurnID = CFG.PLAYER_TURN_ID;
            this.prepareProvinceData(true);
        }
        catch (Exception ex) {
            CFG.exceptionStack((Throwable)ex);
        }
    }

    public final void redistributePointsToLords() {
        if (GameValues.gvPeaceTreaty.REDISTRIBUTE_VASSAL_POINTS_TO_LORD) {
            int j;
            int i;
            int n = i = GameValues.gvPeaceTreaty.REDISTRIBUTE_VASSAL_POINTS_TO_LORD_WHEN_ARE_WAR_LEADERS ? 0 : 1;
            while (i < this.peaceTreatyGD.civsDemandsDefenders.size()) {
                if (!CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID).getIsPlayer() && CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID).getPuppetOfCiv() != ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID) {
                    for (j = 0; j < this.peaceTreatyGD.civsDemandsDefenders.size(); ++j) {
                        if (i == j || CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID).getPuppetOfCiv() != ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iCivID) continue;
                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iVictoryPointsLeft += ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iVictoryPointsLeft;
                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iVictoryPointsLeft = 0;
                        break;
                    }
                }
                ++i;
            }
            int n2 = i = GameValues.gvPeaceTreaty.REDISTRIBUTE_VASSAL_POINTS_TO_LORD_WHEN_ARE_WAR_LEADERS ? 0 : 1;
            while (i < this.peaceTreatyGD.civsDemandsAggressors.size()) {
                if (!CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID).getIsPlayer() && CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID).getPuppetOfCiv() != ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID) {
                    for (j = 0; j < this.peaceTreatyGD.civsDemandsAggressors.size(); ++j) {
                        if (i == j || CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID).getPuppetOfCiv() != ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iCivID) continue;
                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iVictoryPointsLeft += ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iVictoryPointsLeft;
                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iVictoryPointsLeft = 0;
                        break;
                    }
                }
                ++i;
            }
        }
    }

    public final void prepareProvinceData(boolean buildProvincesLost) {
        block121: {
            try {
                int i;
                this.drawProvOwners.clear();
                this.drawProvOwners = new ArrayList<PeaceTreaty_DrawData>();
                ArrayList<Boolean> tempParticipants = new ArrayList<Boolean>();
                ArrayList<Boolean> tempEnemies = new ArrayList<Boolean>();
                for (i = 0; i < CFG.core.getCivsSize(); ++i) {
                    tempParticipants.add(false);
                    tempEnemies.add(false);
                }
                boolean brushInDefenders = false;
                boolean brushInAggressors = false;
                for (i = 0; i < this.peaceTreatyGD.civsDataDefenders.size(); ++i) {
                    int cID = ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i)).iCivID;
                    if (cID <= 0) continue;
                    tempParticipants.set(cID, true);
                    if (cID == this.brushCivID) brushInDefenders = true;
                }
                for (i = 0; i < this.peaceTreatyGD.civsDataAggressors.size(); ++i) {
                    int cID = ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i)).iCivID;
                    if (cID <= 0) continue;
                    tempParticipants.set(cID, true);
                    if (cID == this.brushCivID) brushInAggressors = true;
                }
                boolean isPlayerTreaty = (brushInDefenders || brushInAggressors)
                        && this.brushCivID > 0 && this.brushCivID < CFG.core.getCivsSize()
                        && CFG.core.getCiv(this.brushCivID) != null && CFG.core.getCiv(this.brushCivID).getIsPlayer();
                boolean enemiesAreDefenders = brushInDefenders ? false : (brushInAggressors ? true : this.scoreCountDefenders);
                List<PeaceTreaty_Civs> enemyCivsList = enemiesAreDefenders ? this.peaceTreatyGD.civsDataDefenders : this.peaceTreatyGD.civsDataAggressors;
                for (i = 0; i < enemyCivsList.size(); ++i) {
                    int cID = enemyCivsList.get(i).iCivID;
                    if (cID > 0 && cID < tempEnemies.size()) {
                        tempEnemies.set(cID, true);
                    }
                }
                for (i = 0; i < CFG.core.getProvinSize(); ++i) {
                    int provID = CFG.core.getProv(i).getCivId();
                    if (provID >= 0) {
                        if (((Boolean)tempParticipants.get(CFG.core.getProv(i).getCivId())).booleanValue()) {
                            this.drawProvOwners.add(new PeaceTreaty_DrawData(CFG.core.getProv(i).getCivId(), CFG.core.getProvinceValue(i), false));
                            continue;
                        }
                        this.drawProvOwners.add(new PeaceTreaty_DrawData(CFG.core.getProv(i).getCivId() * -1, CFG.core.getProvinceValue(i), false));
                        continue;
                    }
                    this.drawProvOwners.add(new PeaceTreaty_DrawData(CFG.core.getProv(i).getCivId() * -1, CFG.core.getProvinceValue(i), false));
                }
                if (buildProvincesLost) {
                    int j;
                    int k;
                    boolean tAdd;
                    int u;
                    int i2;
                    try {
                        for (i = this.peaceTreatyGD.civsDataDefenders.size() - 1; i >= 0; --i) {
                            try {
                                for (int j2 = ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i)).lProvincesLost.size() - 1; j2 >= 0; --j2) {
                                    int lostP = ((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i)).lProvincesLost.get((int)j2)).intValue();
                                    if (!isPlayerTreaty || enemiesAreDefenders) {
                                        this.drawProvOwners.get(lostP).isToTake = true;
                                    }
                                    this.drawProvOwners.get(lostP).iCivID = CFG.core.getProv(lostP).getTrueOwnerOfProv();
                                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iTotalNumOfVicotryPoints += CFG.core.getProvinceValue(lostP);
                                }
                            }
                            catch (Exception ex) {
                                CFG.exceptionStack((Throwable)ex);
                            }
                            try {
                                for (int j3 = 0; j3 < CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID).getNumOfProvs(); ++j3) {
                                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iTotalNumOfVicotryPoints += CFG.core.getProvinceValue(CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID).getProvID(j3));
                                }
                                continue;
                            }
                            catch (Exception ex) {
                                CFG.exceptionStack((Throwable)ex);
                            }
                        }
                    }
                    catch (Exception ex) {
                        CFG.exceptionStack((Throwable)ex);
                    }
                    try {
                        for (int i3 = this.peaceTreatyGD.civsDataAggressors.size() - 1; i3 >= 0; --i3) {
                            try {
                                for (int j4 = ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i3)).lProvincesLost.size() - 1; j4 >= 0; --j4) {
                                    int lostP = ((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i3)).lProvincesLost.get((int)j4)).intValue();
                                    if (!isPlayerTreaty || !enemiesAreDefenders) {
                                        this.drawProvOwners.get(lostP).isToTake = true;
                                    }
                                    this.drawProvOwners.get(lostP).iCivID = CFG.core.getProv(lostP).getTrueOwnerOfProv();
                                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i3)).iTotalNumOfVicotryPoints += CFG.core.getProvinceValue(lostP);
                                }
                            }
                            catch (Exception ex) {
                                CFG.exceptionStack((Throwable)ex);
                            }
                            try {
                                for (int j5 = 0; j5 < CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i3)).iCivID).getNumOfProvs(); ++j5) {
                                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i3)).iTotalNumOfVicotryPoints += CFG.core.getProvinceValue(CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i3)).iCivID).getProvID(j5));
                                }
                                continue;
                            }
                            catch (Exception ex) {
                                CFG.exceptionStack((Throwable)ex);
                            }
                        }
                    }
                    catch (Exception ex) {
                        CFG.exceptionStack((Throwable)ex);
                    }
                    for (i2 = this.peaceTreatyGD.civsDemandsAggressors.size() - 1; i2 >= 0; --i2) {
                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).lReleasableCivs = new ArrayList();
                        try {
                            for (int j6 = 0; j6 < CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).iCivID).getNumOfProvs(); ++j6) {
                                if (CFG.core.getProv(CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).iCivID).getProvID(j6)).isOccupied()) continue;
                                for (u = 0; u < CFG.core.getProv(CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).iCivID).getProvID(j6)).getCores().getCivsSize(); ++u) {
                                    if (CFG.core.getProv(CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).iCivID).getProvID(j6)).getCores().getCivID(u) == CFG.core.getProv(CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).iCivID).getProvID(j6)).getCivId() || CFG.core.getCiv(CFG.core.getProv(CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).iCivID).getProvID(j6)).getCores().getCivID(u)).getNumOfProvs() != 0) continue;
                                    tAdd = true;
                                    for (k = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).lReleasableCivs.size() - 1; k >= 0; --k) {
                                        if (((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).lReleasableCivs.get((int)k)).iCivID != CFG.core.getProv(CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).iCivID).getProvID(j6)).getCores().getCivID(u)) continue;
                                        tAdd = false;
                                        ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).lReleasableCivs.get(k)).addProvince(CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).iCivID).getProvID(j6));
                                        break;
                                    }
                                    if (!tAdd) continue;
                                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).lReleasableCivs.add(new PeaceTreaty_ReleaseableVassals(CFG.core.getProv(CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).iCivID).getProvID(j6)).getCores().getCivID(u), CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).iCivID).getProvID(j6)));
                                }
                            }
                        }
                        catch (Exception ex) {
                            CFG.exceptionStack((Throwable)ex);
                        }
                        try {
                            for (int o = ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i2)).lProvincesLost.size() - 1; o >= 0; --o) {
                                for (j = 0; j < CFG.core.getProv(((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i2)).lProvincesLost.get(o)).intValue()).getCores().getCivsSize(); ++j) {
                                    if (CFG.core.getProv(((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i2)).lProvincesLost.get(o)).intValue()).getCores().getCivID(j) == CFG.core.getProv(((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i2)).lProvincesLost.get(o)).intValue()).getCivId() || CFG.core.getCiv(CFG.core.getProv(((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i2)).lProvincesLost.get(o)).intValue()).getCores().getCivID(j)).getNumOfProvs() != 0) continue;
                                    tAdd = true;
                                    for (k = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).lReleasableCivs.size() - 1; k >= 0; --k) {
                                        if (((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).lReleasableCivs.get((int)k)).iCivID != CFG.core.getProv(((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i2)).lProvincesLost.get(o)).intValue()).getCores().getCivID(j)) continue;
                                        tAdd = false;
                                        ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).lReleasableCivs.get(k)).addProvince(((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i2)).lProvincesLost.get(o)).intValue());
                                        break;
                                    }
                                    if (!tAdd) continue;
                                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).lReleasableCivs.add(new PeaceTreaty_ReleaseableVassals(CFG.core.getProv(((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i2)).lProvincesLost.get(o)).intValue()).getCores().getCivID(j), ((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i2)).lProvincesLost.get(o)).intValue()));
                                }
                            }
                            continue;
                        }
                        catch (Exception ex) {
                            CFG.exceptionStack((Throwable)ex);
                        }
                    }
                    for (i2 = this.peaceTreatyGD.civsDemandsDefenders.size() - 1; i2 >= 0; --i2) {
                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).lReleasableCivs = new ArrayList();
                        try {
                            for (int j7 = 0; j7 < CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).iCivID).getNumOfProvs(); ++j7) {
                                if (CFG.core.getProv(CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).iCivID).getProvID(j7)).isOccupied()) continue;
                                for (u = 0; u < CFG.core.getProv(CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).iCivID).getProvID(j7)).getCores().getCivsSize(); ++u) {
                                    if (CFG.core.getProv(CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).iCivID).getProvID(j7)).getCores().getCivID(u) == CFG.core.getProv(CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).iCivID).getProvID(j7)).getCivId() || CFG.core.getCiv(CFG.core.getProv(CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).iCivID).getProvID(j7)).getCores().getCivID(u)).getNumOfProvs() != 0) continue;
                                    tAdd = true;
                                    for (k = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).lReleasableCivs.size() - 1; k >= 0; --k) {
                                        if (((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).lReleasableCivs.get((int)k)).iCivID != CFG.core.getProv(CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).iCivID).getProvID(j7)).getCores().getCivID(u)) continue;
                                        tAdd = false;
                                        ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).lReleasableCivs.get(k)).addProvince(CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).iCivID).getProvID(j7));
                                        break;
                                    }
                                    if (!tAdd) continue;
                                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).lReleasableCivs.add(new PeaceTreaty_ReleaseableVassals(CFG.core.getProv(CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).iCivID).getProvID(j7)).getCores().getCivID(u), CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).iCivID).getProvID(j7)));
                                }
                            }
                        }
                        catch (Exception ex) {
                            CFG.exceptionStack((Throwable)ex);
                        }
                        try {
                            for (int o = ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i2)).lProvincesLost.size() - 1; o >= 0; --o) {
                                for (j = 0; j < CFG.core.getProv(((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i2)).lProvincesLost.get(o)).intValue()).getCores().getCivsSize(); ++j) {
                                    if (CFG.core.getProv(((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i2)).lProvincesLost.get(o)).intValue()).getCores().getCivID(j) == CFG.core.getProv(((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i2)).lProvincesLost.get(o)).intValue()).getCivId() || CFG.core.getCiv(CFG.core.getProv(((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i2)).lProvincesLost.get(o)).intValue()).getCores().getCivID(j)).getNumOfProvs() != 0) continue;
                                    tAdd = true;
                                    for (k = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).lReleasableCivs.size() - 1; k >= 0; --k) {
                                        if (((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).lReleasableCivs.get((int)k)).iCivID != CFG.core.getProv(((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i2)).lProvincesLost.get(o)).intValue()).getCores().getCivID(j)) continue;
                                        tAdd = false;
                                        ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).lReleasableCivs.get(k)).addProvince(((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i2)).lProvincesLost.get(o)).intValue());
                                        break;
                                    }
                                    if (!tAdd) continue;
                                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).lReleasableCivs.add(new PeaceTreaty_ReleaseableVassals(CFG.core.getProv(((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i2)).lProvincesLost.get(o)).intValue()).getCores().getCivID(j), ((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i2)).lProvincesLost.get(o)).intValue()));
                                }
                            }
                            continue;
                        }
                        catch (Exception ex) {
                            CFG.exceptionStack((Throwable)ex);
                        }
                    }
                    try {
                        // Дозволяємо просити будь-які провінції ворогів (навіть неокуповані), якщо вистачає очок перемоги
                        boolean allowUnoccupied = (this.peaceTreatyGD.iWarID >= 0 && CFG.core.getWar(this.peaceTreatyGD.iWarID) != null
                                && !CFG.core.getWar(this.peaceTreatyGD.iWarID).rebelsWar);
                        for (i2 = this.drawProvOwners.size() - 1; i2 >= 0; --i2) {
                            if (!this.drawProvOwners.get(i2).isToTake && allowUnoccupied && CFG.core.getProv(i2) != null
                                    && !CFG.core.getProv(i2).getSeaProv() && CFG.core.getProv(i2).getWastelandLvl() < 0) {
                                int tOwn = CFG.core.getProv(i2).getTrueOwnerOfProv();
                                if (tOwn > 0 && tOwn < tempEnemies.size() && tempEnemies.get(tOwn)) {
                                    this.drawProvOwners.get(i2).isToTake = true;
                                    this.drawProvOwners.get(i2).iCivID = tOwn;
                                }
                            }
                            if (!this.drawProvOwners.get((int)i2).isToTake) continue;
                            this.provsLeftToTake.add(i2);
                        }
                    }
                    catch (Exception ex) {
                        CFG.exceptionStack((Throwable)ex);
                    }
                    this.iProvsLeftToTakeSize = this.provsLeftToTake.size();
                    break block121;
                }
                try {
                    int o;
                    int k;
                    int i4;
                    int k2;
                    boolean isAdded;
                    boolean addCiv;
                    int i5;
                    ArrayList<Boolean> addDefender = new ArrayList<Boolean>();
                    ArrayList<Boolean> addAggressor = new ArrayList<Boolean>();
                    for (i5 = 0; i5 < CFG.core.getWarsSize(); ++i5) {
                        if (!CFG.core.getWar((int)i5).WAR_TAG.equals(this.peaceTreatyGD.WAR_TAG)) continue;
                        this.peaceTreatyGD.iWarID = i5;
                        break;
                    }
                    for (i5 = 0; i5 < CFG.core.getWar(this.peaceTreatyGD.iWarID).getDefendersSize(); ++i5) {
                        addCiv = false;
                        try {
                            for (int j = this.peaceTreatyGD.civsDataDefenders.size() - 1; j >= 0; --j) {
                                if (CFG.core.getWar(this.peaceTreatyGD.iWarID).getDefenderID(i5).getCivID() != ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)j)).iCivID) continue;
                                addCiv = true;
                                break;
                            }
                        }
                        catch (Exception ex) {
                            CFG.exceptionStack((Throwable)ex);
                        }
                        addDefender.add(addCiv);
                    }
                    for (i5 = 0; i5 < CFG.core.getWar(this.peaceTreatyGD.iWarID).getAggressorsSize(); ++i5) {
                        addCiv = false;
                        try {
                            for (int j = this.peaceTreatyGD.civsDataAggressors.size() - 1; j >= 0; --j) {
                                if (CFG.core.getWar(this.peaceTreatyGD.iWarID).getAggressorID(i5).getCivID() != ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)j)).iCivID) continue;
                                addCiv = true;
                                break;
                            }
                        }
                        catch (Exception ex) {
                            CFG.exceptionStack((Throwable)ex);
                        }
                        addAggressor.add(addCiv);
                    }
                    try {
                        for (i5 = this.peaceTreatyGD.civsDataDefenders.size() - 1; i5 >= 0; --i5) {
                            try {
                                PeaceTreaty_Civs tempLost = CFG.core.getWar(this.peaceTreatyGD.iWarID).getDefenders_ProvincesLost(CFG.core.getWar(this.peaceTreatyGD.iWarID).getDefenderID_ByCivID(((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i5)).iCivID), addDefender, addAggressor);
                                for (int j = tempLost.lProvincesLost.size() - 1; j >= 0; --j) {
                                    isAdded = false;
                                    for (k2 = ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i5)).lProvincesLost.size() - 1; k2 >= 0; --k2) {
                                        if (!((Integer)tempLost.lProvincesLost.get(j)).equals(((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i5)).lProvincesLost.get(k2))) continue;
                                        isAdded = true;
                                        break;
                                    }
                                    if (!isAdded) {
                                        ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i5)).lProvincesLost.add((Integer)tempLost.lProvincesLost.get(j));
                                        this.makeDemand_Province((Integer)tempLost.lProvincesLost.get(j), ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i5)).iCivID, ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i5)).iCivID, true);
                                    }
                                    tempLost.lProvincesLost.remove(j);
                                }
                                continue;
                            }
                            catch (Exception exr) {
                                CFG.exceptionStack((Throwable)exr);
                            }
                        }
                    }
                    catch (Exception ex) {
                        CFG.exceptionStack((Throwable)ex);
                    }
                    try {
                        for (int i6 = this.peaceTreatyGD.civsDataAggressors.size() - 1; i6 >= 0; --i6) {
                            try {
                                PeaceTreaty_Civs tempLost = CFG.core.getWar(this.peaceTreatyGD.iWarID).getAggressors_ProvincesLost(CFG.core.getWar(this.peaceTreatyGD.iWarID).getAggressorID_ByCivID(((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i6)).iCivID), addDefender, addAggressor);
                                for (int j = tempLost.lProvincesLost.size() - 1; j >= 0; --j) {
                                    isAdded = false;
                                    for (k2 = ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i6)).lProvincesLost.size() - 1; k2 >= 0; --k2) {
                                        if (!((Integer)tempLost.lProvincesLost.get(j)).equals(((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i6)).lProvincesLost.get(k2))) continue;
                                        isAdded = true;
                                        break;
                                    }
                                    if (!isAdded) {
                                        ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i6)).lProvincesLost.add((Integer)tempLost.lProvincesLost.get(j));
                                        this.makeDemand_Province((Integer)tempLost.lProvincesLost.get(j), ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i6)).iCivID, ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i6)).iCivID, true);
                                    }
                                    tempLost.lProvincesLost.remove(j);
                                }
                                continue;
                            }
                            catch (Exception exr) {
                                CFG.exceptionStack((Throwable)exr);
                            }
                        }
                    }
                    catch (Exception ex) {
                        CFG.exceptionStack((Throwable)ex);
                    }
                    for (i4 = this.peaceTreatyGD.civsDataDefenders.size() - 1; i4 >= 0; --i4) {
                        try {
                            if (CFG.core.getWar(this.peaceTreatyGD.iWarID).getIsAggressor(((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i4)).iCivID) || CFG.core.getWar(this.peaceTreatyGD.iWarID).getIsDefender(((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i4)).iCivID)) {
                                for (int j = ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i4)).lProvincesLost.size() - 1; j >= 0; --j) {
                                    boolean removed;
                                    if (CFG.core.getProv(((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i4)).lProvincesLost.get(j)).intValue()).isOccupied()) {
                                        if (CFG.core.getWar(this.peaceTreatyGD.iWarID).getIsDefender(CFG.core.getProv(((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i4)).lProvincesLost.get(j)).intValue()).getCivId()) || CFG.core.getWar(this.peaceTreatyGD.iWarID).getIsAggressor(CFG.core.getProv(((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i4)).lProvincesLost.get(j)).intValue()).getCivId())) {
                                            this.drawProvOwners.get((int)((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i4)).lProvincesLost.get((int)j)).intValue()).isToTake = true;
                                            this.drawProvOwners.get((int)((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i4)).lProvincesLost.get((int)j)).intValue()).iCivID = CFG.core.getProv(((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i4)).lProvincesLost.get(j)).intValue()).getTrueOwnerOfProv();
                                            continue;
                                        }
                                        removed = false;
                                        block84: for (k = this.peaceTreatyGD.civsDemandsAggressors.size() - 1; k >= 0; --k) {
                                            for (o = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).lDemands.size() - 1; o >= 0; --o) {
                                                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).lDemands.get(o) != ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i4)).lProvincesLost.get(j)) continue;
                                                ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).lDemands.remove(o);
                                                k = -1;
                                                removed = true;
                                                continue block84;
                                            }
                                        }
                                        if (!removed) {
                                            block86: for (k = this.peaceTreatyGD.civsDemandsDefenders.size() - 1; k >= 0; --k) {
                                                for (o = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).lDemands.size() - 1; o >= 0; --o) {
                                                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).lDemands.get(o) != ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i4)).lProvincesLost.get(j)) continue;
                                                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).lDemands.remove(o);
                                                    k = -1;
                                                    removed = true;
                                                    continue block86;
                                                }
                                            }
                                        }
                                        ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i4)).lProvincesLost.remove(j);
                                        continue;
                                    }
                                    removed = false;
                                    block88: for (k = this.peaceTreatyGD.civsDemandsAggressors.size() - 1; k >= 0; --k) {
                                        for (o = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).lDemands.size() - 1; o >= 0; --o) {
                                            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).lDemands.get(o) != ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i4)).lProvincesLost.get(j)) continue;
                                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).lDemands.remove(o);
                                            k = -1;
                                            removed = true;
                                            continue block88;
                                        }
                                    }
                                    if (!removed) {
                                        block90: for (k = this.peaceTreatyGD.civsDemandsDefenders.size() - 1; k >= 0; --k) {
                                            for (o = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).lDemands.size() - 1; o >= 0; --o) {
                                                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).lDemands.get(o) != ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i4)).lProvincesLost.get(j)) continue;
                                                ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).lDemands.remove(o);
                                                k = -1;
                                                removed = true;
                                                continue block90;
                                            }
                                        }
                                    }
                                    ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i4)).lProvincesLost.remove(j);
                                }
                                continue;
                            }
                            this.peaceTreatyGD.civsDataDefenders.remove(i4);
                            this.peaceTreatyGD.civsDemandsDefenders.remove(i4);
                            continue;
                        }
                        catch (Exception ex) {
                            CFG.exceptionStack((Throwable)ex);
                        }
                    }
                    for (i4 = this.peaceTreatyGD.civsDataAggressors.size() - 1; i4 >= 0; --i4) {
                        try {
                            if (CFG.core.getWar(this.peaceTreatyGD.iWarID).getIsAggressor(((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i4)).iCivID) || CFG.core.getWar(this.peaceTreatyGD.iWarID).getIsDefender(((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i4)).iCivID)) {
                                for (int j = ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i4)).lProvincesLost.size() - 1; j >= 0; --j) {
                                    boolean removed;
                                    if (CFG.core.getProv(((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i4)).lProvincesLost.get(j)).intValue()).isOccupied()) {
                                        if (CFG.core.getWar(this.peaceTreatyGD.iWarID).getIsDefender(CFG.core.getProv(((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i4)).lProvincesLost.get(j)).intValue()).getCivId()) || CFG.core.getWar(this.peaceTreatyGD.iWarID).getIsAggressor(CFG.core.getProv(((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i4)).lProvincesLost.get(j)).intValue()).getCivId())) {
                                            this.drawProvOwners.get((int)((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i4)).lProvincesLost.get((int)j)).intValue()).isToTake = true;
                                            this.drawProvOwners.get((int)((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i4)).lProvincesLost.get((int)j)).intValue()).iCivID = CFG.core.getProv(((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i4)).lProvincesLost.get(j)).intValue()).getTrueOwnerOfProv();
                                            continue;
                                        }
                                        removed = false;
                                        block94: for (k = this.peaceTreatyGD.civsDemandsDefenders.size() - 1; k >= 0; --k) {
                                            for (o = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).lDemands.size() - 1; o >= 0; --o) {
                                                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).lDemands.get(o) != ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i4)).lProvincesLost.get(j)) continue;
                                                ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).lDemands.remove(o);
                                                k = -1;
                                                removed = true;
                                                continue block94;
                                            }
                                        }
                                        if (!removed) {
                                            block96: for (k = this.peaceTreatyGD.civsDemandsAggressors.size() - 1; k >= 0; --k) {
                                                for (o = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).lDemands.size() - 1; o >= 0; --o) {
                                                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).lDemands.get(o) != ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i4)).lProvincesLost.get(j)) continue;
                                                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).lDemands.remove(o);
                                                    k = -1;
                                                    removed = true;
                                                    continue block96;
                                                }
                                            }
                                        }
                                        ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i4)).lProvincesLost.remove(j);
                                        continue;
                                    }
                                    removed = false;
                                    block98: for (k = this.peaceTreatyGD.civsDemandsDefenders.size() - 1; k >= 0; --k) {
                                        for (o = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).lDemands.size() - 1; o >= 0; --o) {
                                            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).lDemands.get(o) != ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i4)).lProvincesLost.get(j)) continue;
                                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).lDemands.remove(o);
                                            k = -1;
                                            removed = true;
                                            continue block98;
                                        }
                                    }
                                    if (!removed) {
                                        block100: for (k = this.peaceTreatyGD.civsDemandsAggressors.size() - 1; k >= 0; --k) {
                                            for (o = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).lDemands.size() - 1; o >= 0; --o) {
                                                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).lDemands.get(o) != ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i4)).lProvincesLost.get(j)) continue;
                                                ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).lDemands.remove(o);
                                                k = -1;
                                                removed = true;
                                                continue block100;
                                            }
                                        }
                                    }
                                    ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i4)).lProvincesLost.remove(j);
                                }
                                continue;
                            }
                            this.peaceTreatyGD.civsDataAggressors.remove(i4);
                            this.peaceTreatyGD.civsDemandsAggressors.remove(i4);
                            continue;
                        }
                        catch (Exception ex) {
                            CFG.exceptionStack((Throwable)ex);
                        }
                    }
                    try {
                        for (i4 = this.peaceTreatyGD.civsDemandsDefenders.size() - 1; i4 >= 0; --i4) {
                            for (int j = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i4)).lDemands.size() - 1; j >= 0; --j) {
                                this.drawProvOwners.get((int)((Integer)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i4)).lDemands.get((int)j)).intValue()).isTaken = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i4)).iCivID;
                                this.drawProvOwners.get((int)((Integer)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i4)).lDemands.get((int)j)).intValue()).iCivID = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i4)).iCivID;
                            }
                        }
                    }
                    catch (Exception ex) {
                        CFG.exceptionStack((Throwable)ex);
                    }
                    try {
                        for (int i7 = this.peaceTreatyGD.civsDemandsAggressors.size() - 1; i7 >= 0; --i7) {
                            for (int j = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i7)).lDemands.size() - 1; j >= 0; --j) {
                                this.drawProvOwners.get((int)((Integer)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i7)).lDemands.get((int)j)).intValue()).isTaken = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i7)).iCivID;
                                this.drawProvOwners.get((int)((Integer)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i7)).lDemands.get((int)j)).intValue()).iCivID = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i7)).iCivID;
                            }
                        }
                    }
                    catch (Exception ex) {
                        CFG.exceptionStack((Throwable)ex);
                    }
                }
                catch (Exception ex) {
                    CFG.exceptionStack((Throwable)ex);
                }
            }
            catch (Exception exr) {
                CFG.exceptionStack((Throwable)exr);
            }
        }
    }

    public final void prepareDemansVassalsData() {
        int u;
        int o;
        int k;
        int i;
        for (i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i) {
            try {
                for (int j = 0; j < ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs_TakeControl.size(); ++j) {
                    for (k = 0; k < this.peaceTreatyGD.civsDemandsAggressors.size(); ++k) {
                        if (((PeaceTreaty_ReleaseableVassals_TakeConrol)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs_TakeControl.get((int)j)).iFromCivID != ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).iCivID) continue;
                        for (o = 0; o < ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).lReleasableCivs.size(); ++o) {
                            if (((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).lReleasableCivs.get((int)o)).iCivID != ((PeaceTreaty_ReleaseableVassals_TakeConrol)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs_TakeControl.get((int)j)).iVassalCivID) continue;
                            for (u = 0; u < ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).lReleasableCivs.get((int)o)).lProvinces.size(); ++u) {
                                this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).lReleasableCivs.get((int)o)).lProvinces.get((int)u)).intValue()).iCivID = ((PeaceTreaty_ReleaseableVassals_TakeConrol)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs_TakeControl.get((int)j)).iVassalCivID;
                            }
                        }
                    }
                }
                continue;
            }
            catch (Exception ex) {
                CFG.exceptionStack((Throwable)ex);
            }
        }
        for (i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i) {
            try {
                for (int j = 0; j < ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs_TakeControl.size(); ++j) {
                    for (k = 0; k < this.peaceTreatyGD.civsDemandsDefenders.size(); ++k) {
                        if (((PeaceTreaty_ReleaseableVassals_TakeConrol)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs_TakeControl.get((int)j)).iFromCivID != ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).iCivID) continue;
                        for (o = 0; o < ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).lReleasableCivs.size(); ++o) {
                            if (((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).lReleasableCivs.get((int)o)).iCivID != ((PeaceTreaty_ReleaseableVassals_TakeConrol)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs_TakeControl.get((int)j)).iVassalCivID) continue;
                            for (u = 0; u < ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).lReleasableCivs.get((int)o)).lProvinces.size(); ++u) {
                                this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).lReleasableCivs.get((int)o)).lProvinces.get((int)u)).intValue()).iCivID = ((PeaceTreaty_ReleaseableVassals_TakeConrol)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs_TakeControl.get((int)j)).iVassalCivID;
                            }
                        }
                    }
                }
                continue;
            }
            catch (Exception ex) {
                CFG.exceptionStack((Throwable)ex);
            }
        }
    }

    public final int takeReleaseVassal(int iFromCivID, int nReleaseCivID, int nCivID, int pointsUsedByCivID) {
        int k;
        int o;
        int nID;
        int i;
        block4: for (i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i) {
            try {
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID != iFromCivID) continue;
                for (int j = 0; j < this.peaceTreatyGD.civsDemandsAggressors.size(); ++j) {
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iCivID != nCivID) continue;
                    nID = -1;
                    for (o = 0; o < ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.size(); ++o) {
                        if (((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)o)).iCivID != nReleaseCivID) continue;
                        nID = o;
                        break;
                    }
                    if (nID >= 0) {
                        if (((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).iReleasesToCivID > 0) {
                            if (((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).iReleasesToCivID == nCivID) {
                                ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).iReleasesToCivID = -1;
                                ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iVictoryPointsLeft += ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get(nID)).getScoreValue();
                                ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(j)).removeReleaseVassal_TakeControl(iFromCivID, nReleaseCivID);
                                for (k = 0; k < ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.size(); ++k) {
                                    if (this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isToTake) {
                                        if (this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isTaken > 0) {
                                            if (this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isTaken != ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iCivID) {
                                                int u;
                                                for (u = 0; u < this.peaceTreatyGD.civsDemandsAggressors.size(); ++u) {
                                                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)u)).iCivID == this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iCivID) {
                                                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(u)).removeDemandOnProvince(((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get(k)).intValue());
                                                    }
                                                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)u)).iCivID != this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isTaken) continue;
                                                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)u)).iVictoryPointsLeft += this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iProvinceValue;
                                                }
                                                for (u = 0; u < this.peaceTreatyGD.civsDemandsDefenders.size(); ++u) {
                                                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)u)).iCivID == this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iCivID) {
                                                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(u)).removeDemandOnProvince(((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get(k)).intValue());
                                                    }
                                                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)u)).iCivID != this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isTaken) continue;
                                                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)u)).iVictoryPointsLeft += this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iProvinceValue;
                                                }
                                                ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iVictoryPointsLeft -= this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iProvinceValue;
                                            }
                                        } else {
                                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iVictoryPointsLeft -= this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iProvinceValue;
                                        }
                                        this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isTaken = -1;
                                        this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iCivID = CFG.core.getProv(((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get(k)).intValue()).getCivId();
                                        continue;
                                    }
                                    this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iCivID = CFG.core.getProv(((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get(k)).intValue()).getCivId();
                                }
                                return 0;
                            }
                            return ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).iReleasesToCivID;
                        }
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iVictoryPointsLeft < ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get(nID)).getScoreValue()) {
                            return 0;
                        }
                        ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).iReleasesToCivID = nCivID;
                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iVictoryPointsLeft -= ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get(nID)).getScoreValue();
                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(j)).addReleaseVassal_TakeControl(iFromCivID, nReleaseCivID);
                        for (k = 0; k < ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.size(); ++k) {
                            if (this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isToTake) {
                                if (this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isTaken > 0) {
                                    int u;
                                    for (u = 0; u < this.peaceTreatyGD.civsDemandsAggressors.size(); ++u) {
                                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)u)).iCivID == this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iCivID) {
                                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(u)).removeDemandOnProvince(((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get(k)).intValue());
                                        }
                                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)u)).iCivID != this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isTaken) continue;
                                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)u)).iVictoryPointsLeft += this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iProvinceValue;
                                    }
                                    for (u = 0; u < this.peaceTreatyGD.civsDemandsDefenders.size(); ++u) {
                                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)u)).iCivID == this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iCivID) {
                                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(u)).removeDemandOnProvince(((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get(k)).intValue());
                                        }
                                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)u)).iCivID != this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isTaken) continue;
                                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)u)).iVictoryPointsLeft += this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iProvinceValue;
                                    }
                                    this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isTaken = -1;
                                    this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iCivID = CFG.core.getProv(((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get(k)).intValue()).getTrueOwnerOfProv();
                                }
                                this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isTaken = nCivID;
                            }
                            this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iCivID = nReleaseCivID;
                        }
                        return nCivID;
                    }
                    i = this.peaceTreatyGD.civsDemandsDefenders.size();
                    continue block4;
                }
                continue;
            }
            catch (Exception ex) {
                CFG.exceptionStack((Throwable)ex);
            }
        }
        block13: for (i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i) {
            try {
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID != iFromCivID) continue;
                for (int j = 0; j < this.peaceTreatyGD.civsDemandsDefenders.size(); ++j) {
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iCivID != nCivID) continue;
                    nID = -1;
                    for (o = 0; o < ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.size(); ++o) {
                        if (((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)o)).iCivID != nReleaseCivID) continue;
                        nID = o;
                        break;
                    }
                    if (nID >= 0) {
                        if (((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).iReleasesToCivID > 0) {
                            if (((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).iReleasesToCivID == nCivID) {
                                ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).iReleasesToCivID = -1;
                                ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iVictoryPointsLeft += ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get(nID)).getScoreValue();
                                ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(j)).removeReleaseVassal_TakeControl(iFromCivID, nReleaseCivID);
                                for (k = 0; k < ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.size(); ++k) {
                                    if (this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isToTake) {
                                        if (this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isTaken > 0) {
                                            if (this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isTaken != ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iCivID) {
                                                int u;
                                                for (u = 0; u < this.peaceTreatyGD.civsDemandsDefenders.size(); ++u) {
                                                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)u)).iCivID == this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iCivID) {
                                                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(u)).removeDemandOnProvince(((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get(k)).intValue());
                                                    }
                                                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)u)).iCivID != this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isTaken) continue;
                                                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)u)).iVictoryPointsLeft += this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iProvinceValue;
                                                }
                                                for (u = 0; u < this.peaceTreatyGD.civsDemandsAggressors.size(); ++u) {
                                                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)u)).iCivID == this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iCivID) {
                                                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(u)).removeDemandOnProvince(((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get(k)).intValue());
                                                    }
                                                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)u)).iCivID != this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isTaken) continue;
                                                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)u)).iVictoryPointsLeft += this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iProvinceValue;
                                                }
                                                ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iVictoryPointsLeft -= this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iProvinceValue;
                                            }
                                        } else {
                                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iVictoryPointsLeft -= this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iProvinceValue;
                                        }
                                        this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isTaken = -1;
                                        this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iCivID = CFG.core.getProv(((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get(k)).intValue()).getCivId();
                                        continue;
                                    }
                                    this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iCivID = CFG.core.getProv(((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get(k)).intValue()).getCivId();
                                }
                                return 0;
                            }
                            return ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).iReleasesToCivID;
                        }
                        if (((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get(nID)).getScoreValue() > ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iVictoryPointsLeft) {
                            return 0;
                        }
                        ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).iReleasesToCivID = nCivID;
                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iVictoryPointsLeft -= ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get(nID)).getScoreValue();
                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(j)).addReleaseVassal_TakeControl(iFromCivID, nReleaseCivID);
                        for (k = 0; k < ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.size(); ++k) {
                            if (this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isToTake) {
                                if (this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isTaken > 0) {
                                    int u;
                                    for (u = 0; u < this.peaceTreatyGD.civsDemandsDefenders.size(); ++u) {
                                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)u)).iCivID == this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iCivID) {
                                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(u)).removeDemandOnProvince(((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get(k)).intValue());
                                        }
                                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)u)).iCivID != this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isTaken) continue;
                                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)u)).iVictoryPointsLeft += this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iProvinceValue;
                                    }
                                    for (u = 0; u < this.peaceTreatyGD.civsDemandsAggressors.size(); ++u) {
                                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)u)).iCivID == this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iCivID) {
                                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(u)).removeDemandOnProvince(((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get(k)).intValue());
                                        }
                                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)u)).iCivID != this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isTaken) continue;
                                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)u)).iVictoryPointsLeft += this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iProvinceValue;
                                    }
                                    this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isTaken = -1;
                                    this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iCivID = CFG.core.getProv(((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get(k)).intValue()).getTrueOwnerOfProv();
                                }
                                this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).isTaken = nCivID;
                            }
                            this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)nID)).lProvinces.get((int)k)).intValue()).iCivID = nReleaseCivID;
                        }
                        return nCivID;
                    }
                    i = this.peaceTreatyGD.civsDemandsAggressors.size();
                    continue block13;
                }
                continue;
            }
            catch (Exception ex) {
                CFG.exceptionStack((Throwable)ex);
            }
        }
        return pointsUsedByCivID;
    }

    public final int getGovernment_Cost(int nCivID) {
        try {
            int i;
            for (i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i) {
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID != nCivID) continue;
                return (int)Math.max((float)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iTotalNumOfVicotryPoints * GameValues.gvPeaceTreaty.GOVERNMENT_COST, 1.0f);
            }
            for (i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i) {
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID != nCivID) continue;
                return (int)Math.max((float)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iTotalNumOfVicotryPoints * GameValues.gvPeaceTreaty.GOVERNMENT_COST, 1.0f);
            }
        }
        catch (Exception ex) {
            CFG.exceptionStack((Throwable)ex);
        }
        return 1;
    }

    public final int takeGovernment(int nTakeGovernmentFromCivID, int nCivID, int pointsUsedByCivID) {
        int i;
        for (i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i) {
            try {
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID != nTakeGovernmentFromCivID) continue;
                for (int j = 0; j < this.peaceTreatyGD.civsDemandsAggressors.size(); ++j) {
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iCivID != nCivID) continue;
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).changeGovernmentTypeToCivID > 0) {
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).changeGovernmentTypeToCivID == nCivID) {
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).changeGovernmentTypeToCivID = 0;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iVictoryPointsLeft += this.getGovernment_Cost(nTakeGovernmentFromCivID);
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(j)).removeTakeGovernmentFromCivID(nTakeGovernmentFromCivID);
                            return 0;
                        }
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iVictoryPointsLeft < this.getGovernment_Cost(nTakeGovernmentFromCivID)) {
                            return 0;
                        }
                        for (int k = 0; k < this.peaceTreatyGD.civsDemandsAggressors.size(); ++k) {
                            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).iCivID != ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).changeGovernmentTypeToCivID) continue;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).changeGovernmentTypeToCivID = 0;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).iVictoryPointsLeft += this.getGovernment_Cost(nTakeGovernmentFromCivID);
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(k)).removeTakeGovernmentFromCivID(nTakeGovernmentFromCivID);
                            break;
                        }
                    }
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iVictoryPointsLeft < this.getGovernment_Cost(nTakeGovernmentFromCivID)) {
                        return 0;
                    }
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).changeGovernmentTypeToCivID = nCivID;
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iVictoryPointsLeft -= this.getGovernment_Cost(nTakeGovernmentFromCivID);
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(j)).addTakeGovernmentFromCivID(nTakeGovernmentFromCivID);
                    return nCivID;
                }
                continue;
            }
            catch (Exception ex) {
                CFG.exceptionStack((Throwable)ex);
            }
        }
        for (i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i) {
            try {
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID != nTakeGovernmentFromCivID) continue;
                for (int j = 0; j < this.peaceTreatyGD.civsDemandsDefenders.size(); ++j) {
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iCivID != nCivID) continue;
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).changeGovernmentTypeToCivID > 0) {
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).changeGovernmentTypeToCivID == nCivID) {
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).changeGovernmentTypeToCivID = 0;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iVictoryPointsLeft += this.getGovernment_Cost(nTakeGovernmentFromCivID);
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(j)).removeTakeGovernmentFromCivID(nTakeGovernmentFromCivID);
                            return 0;
                        }
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iVictoryPointsLeft < this.getGovernment_Cost(nTakeGovernmentFromCivID)) {
                            return 0;
                        }
                        for (int k = 0; k < this.peaceTreatyGD.civsDemandsDefenders.size(); ++k) {
                            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).iCivID != ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).changeGovernmentTypeToCivID) continue;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).changeGovernmentTypeToCivID = 0;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).iVictoryPointsLeft += this.getGovernment_Cost(nTakeGovernmentFromCivID);
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(k)).removeTakeGovernmentFromCivID(nTakeGovernmentFromCivID);
                            break;
                        }
                    }
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iVictoryPointsLeft < this.getGovernment_Cost(nTakeGovernmentFromCivID)) {
                        return 0;
                    }
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).changeGovernmentTypeToCivID = nCivID;
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iVictoryPointsLeft -= this.getGovernment_Cost(nTakeGovernmentFromCivID);
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(j)).addTakeGovernmentFromCivID(nTakeGovernmentFromCivID);
                    return nCivID;
                }
                continue;
            }
            catch (Exception ex) {
                CFG.exceptionStack((Throwable)ex);
            }
        }
        return pointsUsedByCivID;
    }

    public final int getReligion_Cost(int nCivID) {
        try {
            int i;
            for (i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i) {
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID != nCivID) continue;
                return (int)Math.max((float)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iTotalNumOfVicotryPoints * GameValues.gvPeaceTreaty.RELIGION_COST, 1.0f);
            }
            for (i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i) {
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID != nCivID) continue;
                return (int)Math.max((float)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iTotalNumOfVicotryPoints * GameValues.gvPeaceTreaty.RELIGION_COST, 1.0f);
            }
        }
        catch (Exception ex) {
            CFG.exceptionStack((Throwable)ex);
        }
        return 1;
    }

    public final int takeReligion(int nTakeReligionFromCivID, int nCivID, int pointsUsedByCivID) {
        int i;
        for (i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i) {
            try {
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID != nTakeReligionFromCivID) continue;
                for (int j = 0; j < this.peaceTreatyGD.civsDemandsAggressors.size(); ++j) {
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iCivID != nCivID) continue;
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).changeReligionToCivID > 0) {
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).changeReligionToCivID == nCivID) {
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).changeReligionToCivID = 0;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iVictoryPointsLeft += this.getReligion_Cost(nTakeReligionFromCivID);
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(j)).removeTakeReligionFromCivID(nTakeReligionFromCivID);
                            return 0;
                        }
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iVictoryPointsLeft < this.getReligion_Cost(nTakeReligionFromCivID)) {
                            return 0;
                        }
                        for (int k = 0; k < this.peaceTreatyGD.civsDemandsAggressors.size(); ++k) {
                            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).iCivID != ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).changeReligionToCivID) continue;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).changeReligionToCivID = 0;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).iVictoryPointsLeft += this.getReligion_Cost(nTakeReligionFromCivID);
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(k)).removeTakeReligionFromCivID(nTakeReligionFromCivID);
                            break;
                        }
                    }
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iVictoryPointsLeft < this.getReligion_Cost(nTakeReligionFromCivID)) {
                        return 0;
                    }
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).changeReligionToCivID = nCivID;
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iVictoryPointsLeft -= this.getReligion_Cost(nTakeReligionFromCivID);
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(j)).addTakeReligionFromCivID(nTakeReligionFromCivID);
                    return nCivID;
                }
                continue;
            }
            catch (Exception ex) {
                CFG.exceptionStack((Throwable)ex);
            }
        }
        for (i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i) {
            try {
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID != nTakeReligionFromCivID) continue;
                for (int j = 0; j < this.peaceTreatyGD.civsDemandsDefenders.size(); ++j) {
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iCivID != nCivID) continue;
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).changeReligionToCivID > 0) {
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).changeReligionToCivID == nCivID) {
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).changeReligionToCivID = 0;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iVictoryPointsLeft += this.getReligion_Cost(nTakeReligionFromCivID);
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(j)).removeTakeReligionFromCivID(nTakeReligionFromCivID);
                            return 0;
                        }
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iVictoryPointsLeft < this.getReligion_Cost(nTakeReligionFromCivID)) {
                            return 0;
                        }
                        for (int k = 0; k < this.peaceTreatyGD.civsDemandsDefenders.size(); ++k) {
                            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).iCivID != ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).changeReligionToCivID) continue;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).changeReligionToCivID = 0;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).iVictoryPointsLeft += this.getReligion_Cost(nTakeReligionFromCivID);
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(k)).removeTakeReligionFromCivID(nTakeReligionFromCivID);
                            break;
                        }
                    }
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iVictoryPointsLeft < this.getReligion_Cost(nTakeReligionFromCivID)) {
                        return 0;
                    }
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).changeReligionToCivID = nCivID;
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iVictoryPointsLeft -= this.getReligion_Cost(nTakeReligionFromCivID);
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(j)).addTakeReligionFromCivID(nTakeReligionFromCivID);
                    return nCivID;
                }
                continue;
            }
            catch (Exception ex) {
                CFG.exceptionStack((Throwable)ex);
            }
        }
        return pointsUsedByCivID;
    }

    public final int getVassalization_Cost(int nCivID) {
        try {
            int i;
            for (i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i) {
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID != nCivID) continue;
                return (int)Math.max((float)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iTotalNumOfVicotryPoints * 0.4f, 1.0f);
            }
            for (i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i) {
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID != nCivID) continue;
                return (int)Math.max((float)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iTotalNumOfVicotryPoints * 0.4f, 1.0f);
            }
        }
        catch (Exception ex) {
            CFG.exceptionStack((Throwable)ex);
        }
        return 1;
    }

    public final int takeVassalize(int nVasslizeCivID, int nCivID, int pointsUsedByCivID) {
        int i;
        for (i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i) {
            try {
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID != nVasslizeCivID) continue;
                for (int j = 0; j < this.peaceTreatyGD.civsDemandsAggressors.size(); ++j) {
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iCivID != nCivID) continue;
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iWillBecomeVassalOfCivID > 0) {
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iWillBecomeVassalOfCivID == nCivID) {
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iWillBecomeVassalOfCivID = 0;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iVictoryPointsLeft += this.getVassalization_Cost(nVasslizeCivID);
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(j)).removeWillVassalizeCivID(nVasslizeCivID);
                            if (CFG.menus.getInGame_PeaceTreaty()) {
                                if (!CFG.core.getCiv(nCivID).getIsPlayer()) {
                                    CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                                }
                                CFG.menus.rebuildInGame_PeaceTreaty_Scores();
                            }
                            return 0;
                        }
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iVictoryPointsLeft < this.getVassalization_Cost(nVasslizeCivID)) {
                            if (CFG.menus.getInGame_PeaceTreaty()) {
                                if (!CFG.core.getCiv(nCivID).getIsPlayer()) {
                                    CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                                }
                                CFG.menus.rebuildInGame_PeaceTreaty_Scores();
                            }
                            return 0;
                        }
                        for (int k = 0; k < this.peaceTreatyGD.civsDemandsAggressors.size(); ++k) {
                            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).iCivID != ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iWillBecomeVassalOfCivID) continue;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iWillBecomeVassalOfCivID = 0;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).iVictoryPointsLeft += this.getVassalization_Cost(nVasslizeCivID);
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(k)).removeWillVassalizeCivID(nVasslizeCivID);
                            break;
                        }
                    }
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iVictoryPointsLeft < this.getVassalization_Cost(nVasslizeCivID)) {
                        if (CFG.menus.getInGame_PeaceTreaty()) {
                            if (!CFG.core.getCiv(nCivID).getIsPlayer()) {
                                CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                            }
                            CFG.menus.rebuildInGame_PeaceTreaty_Scores();
                        }
                        return 0;
                    }
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iWillBecomeVassalOfCivID = nCivID;
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iVictoryPointsLeft -= this.getVassalization_Cost(nVasslizeCivID);
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(j)).addWillVassalizeCivID(nVasslizeCivID);
                    if (CFG.menus.getInGame_PeaceTreaty()) {
                        if (!CFG.core.getCiv(nCivID).getIsPlayer()) {
                            CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                        }
                        CFG.menus.rebuildInGame_PeaceTreaty_Scores();
                    }
                    return nCivID;
                }
                continue;
            }
            catch (Exception ex) {
                CFG.exceptionStack((Throwable)ex);
            }
        }
        for (i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i) {
            try {
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID != nVasslizeCivID) continue;
                for (int j = 0; j < this.peaceTreatyGD.civsDemandsDefenders.size(); ++j) {
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iCivID != nCivID) continue;
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iWillBecomeVassalOfCivID > 0) {
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iWillBecomeVassalOfCivID == nCivID) {
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iWillBecomeVassalOfCivID = 0;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iVictoryPointsLeft += this.getVassalization_Cost(nVasslizeCivID);
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(j)).removeWillVassalizeCivID(nVasslizeCivID);
                            if (CFG.menus.getInGame_PeaceTreaty()) {
                                if (!CFG.core.getCiv(nCivID).getIsPlayer()) {
                                    CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                                }
                                CFG.menus.rebuildInGame_PeaceTreaty_Scores();
                            }
                            return 0;
                        }
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iVictoryPointsLeft < this.getVassalization_Cost(nVasslizeCivID)) {
                            if (CFG.menus.getInGame_PeaceTreaty()) {
                                if (!CFG.core.getCiv(nCivID).getIsPlayer()) {
                                    CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                                }
                                CFG.menus.rebuildInGame_PeaceTreaty_Scores();
                            }
                            return 0;
                        }
                        for (int k = 0; k < this.peaceTreatyGD.civsDemandsDefenders.size(); ++k) {
                            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).iCivID != ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iWillBecomeVassalOfCivID) continue;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iWillBecomeVassalOfCivID = 0;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).iVictoryPointsLeft += this.getVassalization_Cost(nVasslizeCivID);
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(k)).removeWillVassalizeCivID(nVasslizeCivID);
                            break;
                        }
                    }
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iVictoryPointsLeft < this.getVassalization_Cost(nVasslizeCivID)) {
                        if (CFG.menus.getInGame_PeaceTreaty()) {
                            if (!CFG.core.getCiv(nCivID).getIsPlayer()) {
                                CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                            }
                            CFG.menus.rebuildInGame_PeaceTreaty_Scores();
                        }
                        return 0;
                    }
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iWillBecomeVassalOfCivID = nCivID;
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iVictoryPointsLeft -= this.getVassalization_Cost(nVasslizeCivID);
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(j)).addWillVassalizeCivID(nVasslizeCivID);
                    if (CFG.menus.getInGame_PeaceTreaty()) {
                        if (!CFG.core.getCiv(nCivID).getIsPlayer()) {
                            CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                        }
                        CFG.menus.rebuildInGame_PeaceTreaty_Scores();
                    }
                    return nCivID;
                }
                continue;
            }
            catch (Exception ex) {
                CFG.exceptionStack((Throwable)ex);
            }
        }
        return pointsUsedByCivID;
    }

    public final int getWarReparation_Cost(int nCivID) {
        try {
            int i;
            for (i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i) {
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID != nCivID) continue;
                return (int)Math.max((float)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iTotalNumOfVicotryPoints * 0.1f, 1.0f);
            }
            for (i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i) {
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID != nCivID) continue;
                return (int)Math.max((float)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iTotalNumOfVicotryPoints * 0.1f, 1.0f);
            }
        }
        catch (Exception ex) {
            CFG.exceptionStack((Throwable)ex);
        }
        return 1;
    }

    public final int takeWarReparations(int nWarRepartionsFromCivID, int nCivID, int pointsUsedByCivID) {
        int i;
        for (i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i) {
            try {
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID != nWarRepartionsFromCivID) continue;
                for (int j = 0; j < this.peaceTreatyGD.civsDemandsAggressors.size(); ++j) {
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iCivID != nCivID) continue;
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iPaysWarReparationsToCivID > 0) {
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iPaysWarReparationsToCivID == nCivID) {
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iPaysWarReparationsToCivID = 0;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iVictoryPointsLeft += this.getWarReparation_Cost(nWarRepartionsFromCivID);
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(j)).removeWarReparationsFromCivID(nWarRepartionsFromCivID);
                            return 0;
                        }
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iVictoryPointsLeft < this.getWarReparation_Cost(nWarRepartionsFromCivID)) {
                            return 0;
                        }
                        for (int k = 0; k < this.peaceTreatyGD.civsDemandsAggressors.size(); ++k) {
                            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).iCivID != ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iPaysWarReparationsToCivID) continue;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iPaysWarReparationsToCivID = 0;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)k)).iVictoryPointsLeft += this.getWarReparation_Cost(nWarRepartionsFromCivID);
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(k)).removeWarReparationsFromCivID(nWarRepartionsFromCivID);
                            break;
                        }
                    }
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iVictoryPointsLeft < this.getWarReparation_Cost(nWarRepartionsFromCivID)) {
                        return 0;
                    }
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iPaysWarReparationsToCivID = nCivID;
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)j)).iVictoryPointsLeft -= this.getWarReparation_Cost(nWarRepartionsFromCivID);
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(j)).addWarReparationsFromCivID(nWarRepartionsFromCivID);
                    return nCivID;
                }
                continue;
            }
            catch (Exception ex) {
                CFG.exceptionStack((Throwable)ex);
            }
        }
        for (i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i) {
            try {
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID != nWarRepartionsFromCivID) continue;
                for (int j = 0; j < this.peaceTreatyGD.civsDemandsDefenders.size(); ++j) {
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iCivID != nCivID) continue;
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iPaysWarReparationsToCivID > 0) {
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iPaysWarReparationsToCivID == nCivID) {
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iPaysWarReparationsToCivID = 0;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iVictoryPointsLeft += this.getWarReparation_Cost(nWarRepartionsFromCivID);
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(j)).removeWarReparationsFromCivID(nWarRepartionsFromCivID);
                            return 0;
                        }
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iVictoryPointsLeft < this.getWarReparation_Cost(nWarRepartionsFromCivID)) {
                            return 0;
                        }
                        for (int k = 0; k < this.peaceTreatyGD.civsDemandsDefenders.size(); ++k) {
                            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).iCivID != ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iPaysWarReparationsToCivID) continue;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iPaysWarReparationsToCivID = 0;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)k)).iVictoryPointsLeft += this.getWarReparation_Cost(nWarRepartionsFromCivID);
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(k)).removeWarReparationsFromCivID(nWarRepartionsFromCivID);
                            break;
                        }
                    }
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iVictoryPointsLeft < this.getWarReparation_Cost(nWarRepartionsFromCivID)) {
                        return 0;
                    }
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iPaysWarReparationsToCivID = nCivID;
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)j)).iVictoryPointsLeft -= this.getWarReparation_Cost(nWarRepartionsFromCivID);
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(j)).addWarReparationsFromCivID(nWarRepartionsFromCivID);
                    return nCivID;
                }
                continue;
            }
            catch (Exception ex) {
                CFG.exceptionStack((Throwable)ex);
            }
        }
        return pointsUsedByCivID;
    }

    public final boolean takeProvince(int nProvinceID, int nCivID, int pointsUsedByCivID) {
        block18: {
            try {
                if (nProvinceID < 0 || CFG.core.getProv(nProvinceID).getSeaProv() || !this.drawProvOwners.get((int)nProvinceID).isToTake) break block18;
                int trueOwner = CFG.core.getProv(nProvinceID).getTrueOwnerOfProv();
                if (!this.isOpposingSide(pointsUsedByCivID, trueOwner)) break block18;
                // Якщо отримувач (nCivID) — третя сторона (повернення ядер), перемикаємо повернення напряму з поверненням/зняттям очок
                if (this.getDemandsObj(nCivID) == null && nCivID > 0 && nCivID != pointsUsedByCivID) {
                    if (this.drawProvOwners.get(nProvinceID).isTaken == pointsUsedByCivID && this.drawProvOwners.get(nProvinceID).iCivID == nCivID) {
                        this.adjustCivVictoryPoints(pointsUsedByCivID, this.drawProvOwners.get(nProvinceID).iProvinceValue);
                        this.drawProvOwners.get(nProvinceID).isTaken = -1;
                        this.drawProvOwners.get(nProvinceID).iCivID = trueOwner;
                        this.addProvincesLeftToTake(nProvinceID);
                        removePendingCoreReturn(nProvinceID);
                        if (CFG.menus.getInGame_PeaceTreaty()) CFG.menus.rebuildInGame_PeaceTreaty_Scores();
                        return false;
                    } else if (this.drawProvOwners.get(nProvinceID).isTaken <= 0) {
                        int pCost = this.drawProvOwners.get(nProvinceID).iProvinceValue;
                        if (this.getCivVictoryPointsLeft(pointsUsedByCivID) < pCost) return false;
                        this.adjustCivVictoryPoints(pointsUsedByCivID, -pCost);
                        this.drawProvOwners.get(nProvinceID).isTaken = pointsUsedByCivID;
                        this.drawProvOwners.get(nProvinceID).iCivID = nCivID;
                        this.removeProvincesLeftToTake(nProvinceID);
                        queueThirdPartyCoreReturn(nProvinceID, trueOwner, nCivID, pointsUsedByCivID);
                        if (CFG.menus.getInGame_PeaceTreaty()) CFG.menus.rebuildInGame_PeaceTreaty_Scores();
                        return true;
                    }
                }
                this.iLastTakenID = nProvinceID;
                if (this.drawProvOwners.get((int)nProvinceID).isTaken > 0) {
                    int i;
                    if (this.drawProvOwners.get((int)nProvinceID).iCivID == nCivID) {
                        int i2;
                        for (i2 = 0; i2 < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i2) {
                            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).iCivID == this.drawProvOwners.get((int)nProvinceID).iCivID) {
                                ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(i2)).removeDemandOnProvince(nProvinceID);
                                this.addProvincesLeftToTake(nProvinceID);
                            }
                            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).iCivID != this.drawProvOwners.get((int)nProvinceID).isTaken) continue;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i2)).iVictoryPointsLeft += this.drawProvOwners.get((int)nProvinceID).iProvinceValue;
                            if (!CFG.menus.getInGame_PeaceTreaty()) continue;
                            CFG.menus.rebuildInGame_PeaceTreaty_Scores();
                        }
                        for (i2 = 0; i2 < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i2) {
                            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).iCivID == this.drawProvOwners.get((int)nProvinceID).iCivID) {
                                ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(i2)).removeDemandOnProvince(nProvinceID);
                                this.addProvincesLeftToTake(nProvinceID);
                            }
                            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).iCivID != this.drawProvOwners.get((int)nProvinceID).isTaken) continue;
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i2)).iVictoryPointsLeft += this.drawProvOwners.get((int)nProvinceID).iProvinceValue;
                            if (!CFG.menus.getInGame_PeaceTreaty()) continue;
                            CFG.menus.rebuildInGame_PeaceTreaty_Scores();
                        }
                        this.drawProvOwners.get((int)nProvinceID).isTaken = -1;
                        this.drawProvOwners.get((int)nProvinceID).iCivID = CFG.core.getProv(nProvinceID).getTrueOwnerOfProv();
                        break block18;
                    }
                    for (i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i) {
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID == this.drawProvOwners.get((int)nProvinceID).iCivID) {
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(i)).removeDemandOnProvince(nProvinceID);
                            this.addProvincesLeftToTake(nProvinceID);
                        }
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID != this.drawProvOwners.get((int)nProvinceID).isTaken) continue;
                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iVictoryPointsLeft += this.drawProvOwners.get((int)nProvinceID).iProvinceValue;
                    }
                    for (i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i) {
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID == this.drawProvOwners.get((int)nProvinceID).iCivID) {
                            ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(i)).removeDemandOnProvince(nProvinceID);
                            this.addProvincesLeftToTake(nProvinceID);
                        }
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID != this.drawProvOwners.get((int)nProvinceID).isTaken) continue;
                        ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iVictoryPointsLeft += this.drawProvOwners.get((int)nProvinceID).iProvinceValue;
                    }
                    this.drawProvOwners.get((int)nProvinceID).isTaken = -1;
                    if (this.makeDemand_Province(nProvinceID, nCivID, pointsUsedByCivID)) {
                        this.removeProvincesLeftToTake(nProvinceID);
                        CFG.core.setActiveProvID(-1);
                        this.AIUseVictoryPoints();
                        return true;
                    }
                    CFG.core.setActiveProvID(-1);
                    this.AIUseVictoryPoints();
                    return false;
                }
                if (this.makeDemand_Province(nProvinceID, nCivID, pointsUsedByCivID)) {
                    this.removeProvincesLeftToTake(nProvinceID);
                    try {
                        CFG.core.setActiveProvID(-1);
                    }
                    catch (Exception i) {
                        // empty catch block
                    }
                    this.AIUseVictoryPoints();
                    return true;
                }
                try {
                    CFG.core.setActiveProvID(-1);
                }
                catch (Exception i) {
                    // empty catch block
                }
                return false;
            }
            catch (Exception ex) {
                CFG.exceptionStack((Throwable)ex);
            }
        }
        return false;
    }

    public final boolean makeDemand_Province(int nProvinceID, int nCivID, int pointsUsedByCivID) {
        return this.makeDemand_Province(nProvinceID, nCivID, pointsUsedByCivID, false);
    }

    public final boolean makeDemand_Province(int nProvinceID, int nCivID, int pointsUsedByCivID, boolean free_ToTrueOwner) {
        try {
            int i;
            if (nCivID != pointsUsedByCivID && CFG.core.getProv(nProvinceID).getTrueOwnerOfProv() == nCivID) {
                pointsUsedByCivID = nCivID;
            }
            if (!free_ToTrueOwner) {
                for (i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i) {
                    if (this.drawProvOwners.get((int)nProvinceID).isTaken > 0) {
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID != pointsUsedByCivID) continue;
                        if (this.drawProvOwners.get((int)nProvinceID).isTaken == pointsUsedByCivID) break;
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iVictoryPointsLeft >= this.drawProvOwners.get((int)nProvinceID).iProvinceValue) continue;
                        return false;
                    }
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID != pointsUsedByCivID || ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iVictoryPointsLeft >= this.drawProvOwners.get((int)nProvinceID).iProvinceValue) continue;
                    return false;
                }
                for (i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i) {
                    if (this.drawProvOwners.get((int)nProvinceID).isTaken > 0) {
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID != pointsUsedByCivID) continue;
                        if (this.drawProvOwners.get((int)nProvinceID).isTaken == pointsUsedByCivID) break;
                        if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iVictoryPointsLeft >= this.drawProvOwners.get((int)nProvinceID).iProvinceValue) continue;
                        return false;
                    }
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID != pointsUsedByCivID || ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iVictoryPointsLeft >= this.drawProvOwners.get((int)nProvinceID).iProvinceValue) continue;
                    return false;
                }
            }
            for (i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i) {
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID == nCivID) {
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(i)).addDemandOnProvince(nProvinceID);
                }
                if (this.drawProvOwners.get((int)nProvinceID).isTaken > 0) {
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID != this.drawProvOwners.get((int)nProvinceID).iCivID) continue;
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(i)).removeDemandOnProvince(nProvinceID);
                    continue;
                }
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID != pointsUsedByCivID) continue;
                ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iVictoryPointsLeft -= this.drawProvOwners.get((int)nProvinceID).iProvinceValue;
            }
            for (i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i) {
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID == nCivID) {
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(i)).addDemandOnProvince(nProvinceID);
                }
                if (this.drawProvOwners.get((int)nProvinceID).isTaken > 0) {
                    if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID != this.drawProvOwners.get((int)nProvinceID).iCivID) continue;
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(i)).removeDemandOnProvince(nProvinceID);
                    continue;
                }
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID != pointsUsedByCivID) continue;
                ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iVictoryPointsLeft -= this.drawProvOwners.get((int)nProvinceID).iProvinceValue;
            }
            this.drawProvOwners.get((int)nProvinceID).isTaken = pointsUsedByCivID;
            this.drawProvOwners.get((int)nProvinceID).iCivID = nCivID;
            if (CFG.menus.getInGame_PeaceTreaty()) {
                CFG.menus.rebuildInGame_PeaceTreaty_Scores();
            }
        }
        catch (Exception ex) {
            CFG.exceptionStack((Throwable)ex);
        }
        return true;
    }

    public final void preparePeaceTreatyToSend(int iFromCivID) {
        try {
            int k;
            int k2;
            int numOfConnections_Enemies;
            int numOfConnections_Own;
            int j;
            int i;
            int j2;
            int i2;
            for (i2 = 0; i2 < this.peaceTreatyGD.civsDataDefenders.size(); ++i2) {
                for (j2 = 0; j2 < ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i2)).lProvincesLost.size(); ++j2) {
                    if (this.drawProvOwners.get((int)((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i2)).lProvincesLost.get((int)j2)).intValue()).isTaken >= 0) continue;
                    this.makeDemand_Province((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i2)).lProvincesLost.get(j2), ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i2)).iCivID, ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i2)).iCivID, true);
                }
            }
            for (i2 = 0; i2 < this.peaceTreatyGD.civsDataAggressors.size(); ++i2) {
                for (j2 = 0; j2 < ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i2)).lProvincesLost.size(); ++j2) {
                    if (this.drawProvOwners.get((int)((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i2)).lProvincesLost.get((int)j2)).intValue()).isTaken >= 0) continue;
                    this.makeDemand_Province((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i2)).lProvincesLost.get(j2), ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i2)).iCivID, ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i2)).iCivID, true);
                }
            }
            boolean updateData = false;
            for (i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i) {
                if (CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID).getIsPlayer()) continue;
                for (j = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lDemands.size() - 1; j >= 0; --j) {
                    numOfConnections_Own = 0;
                    numOfConnections_Enemies = 0;
                    for (k2 = 0; k2 < CFG.core.getProv(((Integer)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lDemands.get(j)).intValue()).getNeighProvincesSize(); ++k2) {
                        if (this.drawProvOwners.get((int)CFG.core.getProv((int)((Integer)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lDemands.get((int)j)).intValue()).getNeighProvinces((int)k2)).iCivID == ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID) {
                            ++numOfConnections_Own;
                            continue;
                        }
                        if (this.drawProvOwners.get((int)CFG.core.getProv((int)((Integer)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lDemands.get((int)j)).intValue()).getNeighProvinces((int)k2)).iCivID >= 0 && !CFG.core.getCivsAtWar(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID, this.drawProvOwners.get((int)CFG.core.getProv((int)((Integer)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lDemands.get((int)j)).intValue()).getNeighProvinces((int)k2)).iCivID)) continue;
                        ++numOfConnections_Enemies;
                    }
                    if (numOfConnections_Own > 0 || numOfConnections_Enemies <= 0 || CFG.core.getProv(((Integer)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lDemands.get(j)).intValue()).getNeighProvincesSize() <= 2 && CFG.core.getProv(((Integer)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lDemands.get(j)).intValue()).getNeighSeaProvincesSize() > 0) continue;
                    int pRemDef = ((Integer)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lDemands.get((int)j)).intValue();
                    this.drawProvOwners.get(pRemDef).isTaken = -1;
                    this.drawProvOwners.get(pRemDef).iCivID = CFG.core.getProv(pRemDef).getCivId() * -1;
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(i)).removeDemandOnProvince(pRemDef);
                    updateData = true;
                }
            }
            for (i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i) {
                if (CFG.core.getCiv(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID).getIsPlayer()) continue;
                for (j = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lDemands.size() - 1; j >= 0; --j) {
                    numOfConnections_Own = 0;
                    numOfConnections_Enemies = 0;
                    for (k2 = 0; k2 < CFG.core.getProv(((Integer)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lDemands.get(j)).intValue()).getNeighProvincesSize(); ++k2) {
                        if (this.drawProvOwners.get((int)CFG.core.getProv((int)((Integer)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lDemands.get((int)j)).intValue()).getNeighProvinces((int)k2)).iCivID == ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID) {
                            ++numOfConnections_Own;
                            continue;
                        }
                        if (this.drawProvOwners.get((int)CFG.core.getProv((int)((Integer)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lDemands.get((int)j)).intValue()).getNeighProvinces((int)k2)).iCivID >= 0 && !CFG.core.getCivsAtWar(((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID, this.drawProvOwners.get((int)CFG.core.getProv((int)((Integer)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lDemands.get((int)j)).intValue()).getNeighProvinces((int)k2)).iCivID)) continue;
                        ++numOfConnections_Enemies;
                    }
                    if (numOfConnections_Own > 0 || numOfConnections_Enemies <= 0 || CFG.core.getProv(((Integer)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lDemands.get(j)).intValue()).getNeighProvincesSize() <= 2 && CFG.core.getProv(((Integer)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lDemands.get(j)).intValue()).getNeighSeaProvincesSize() > 0) continue;
                    int pRemAgg = ((Integer)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lDemands.get((int)j)).intValue();
                    this.drawProvOwners.get(pRemAgg).isTaken = -1;
                    this.drawProvOwners.get(pRemAgg).iCivID = CFG.core.getProv(pRemAgg).getCivId() * -1;
                    ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(i)).removeDemandOnProvince(pRemAgg);
                    updateData = true;
                }
            }
            if (updateData) {
                for (i = 0; i < this.peaceTreatyGD.civsDataDefenders.size(); ++i) {
                    for (j = 0; j < ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i)).lProvincesLost.size(); ++j) {
                        if (this.drawProvOwners.get((int)((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i)).lProvincesLost.get((int)j)).intValue()).isTaken >= 0) continue;
                        this.makeDemand_Province((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i)).lProvincesLost.get(j), ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i)).iCivID, ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataDefenders.get((int)i)).iCivID, true);
                    }
                }
                for (i = 0; i < this.peaceTreatyGD.civsDataAggressors.size(); ++i) {
                    for (j = 0; j < ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i)).lProvincesLost.size(); ++j) {
                        if (this.drawProvOwners.get((int)((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i)).lProvincesLost.get((int)j)).intValue()).isTaken >= 0) continue;
                        this.makeDemand_Province((Integer)((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i)).lProvincesLost.get(j), ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i)).iCivID, ((PeaceTreaty_Civs)this.peaceTreatyGD.civsDataAggressors.get((int)i)).iCivID, true);
                    }
                }
            }
            for (i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i) {
                for (j = 0; j < ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.size(); ++j) {
                    for (k = ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)j)).lProvinces.size() - 1; k >= 0; --k) {
                        if (this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)j)).lProvinces.get((int)k)).intValue()).iCivID == ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)j)).iCivID) continue;
                        ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).lReleasableCivs.get((int)j)).lProvinces.remove(k);
                    }
                }
                if (iFromCivID != ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).iCivID) continue;
                ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get((int)i)).peaceTreatyAccepted = true;
            }
            for (i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i) {
                for (j = 0; j < ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.size(); ++j) {
                    for (k = ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)j)).lProvinces.size() - 1; k >= 0; --k) {
                        if (this.drawProvOwners.get((int)((Integer)((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)j)).lProvinces.get((int)k)).intValue()).iCivID == ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)j)).iCivID) continue;
                        ((PeaceTreaty_ReleaseableVassals)((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).lReleasableCivs.get((int)j)).lProvinces.remove(k);
                    }
                }
                if (iFromCivID != ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).iCivID) continue;
                ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get((int)i)).peaceTreatyAccepted = true;
            }
        }
        catch (Exception ex) {
            CFG.exceptionStack((Throwable)ex);
        }
    }

    public static int getProposal_Positive(boolean scoreCountDefenders) {
        int out = 0;
        return out;
    }

    public static int getProposal_Negative(boolean scoreCountDefenders) {
        int out = 0;
        return out;
    }

    public final boolean isOpposingSide(int civA, int civB) {
        if (civA <= 0 || civB <= 0 || civA == civB) return false;
        boolean aDef = false;
        boolean bAgg = false;
        for (int i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); i++) {
            int id = ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(i)).iCivID;
            if (id == civA) aDef = true;
            if (id == civB) bAgg = true;
        }
        if (aDef) {
            for (int i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); i++) {
                if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(i)).iCivID == civB) return true;
            }
            return false;
        }
        boolean aAgg = false;
        for (int i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); i++) {
            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(i)).iCivID == civA) aAgg = true;
        }
        return aAgg && bAgg;
    }

    public final int getCivVictoryPointsLeftPublic(int civID) {
        return this.getCivVictoryPointsLeft(civID);
    }

    public final void adjustCivVictoryPoints(int civID, int delta) {
        PeaceTreaty_Demands d = this.getDemandsObj(civID);
        if (d != null) {
            d.iVictoryPointsLeft = Math.max(0, d.iVictoryPointsLeft + delta);
        }
    }

    public final List<PeaceTreaty_Demands> getOpposingDemandsListPublic(int civID) {
        return this.getOpposingDemandsList(civID);
    }

    public final PeaceTreaty_Demands getDemandsObjPublic(int civID) {
        return this.getDemandsObj(civID);
    }

    private int getCivVictoryPointsLeft(int civID) {
        for (int i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i) {
            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(i)).iCivID == civID) {
                return ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(i)).iVictoryPointsLeft;
            }
        }
        for (int i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i) {
            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(i)).iCivID == civID) {
                return ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(i)).iVictoryPointsLeft;
            }
        }
        return 0;
    }

    private int getDemandedProvsCount(int civID) {
        for (int i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i) {
            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(i)).iCivID == civID) {
                return ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(i)).lDemands.size();
            }
        }
        for (int i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i) {
            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(i)).iCivID == civID) {
                return ((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(i)).lDemands.size();
            }
        }
        return 0;
    }

    private PeaceTreaty_Demands getDemandsObj(int civID) {
        for (int i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i) {
            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(i)).iCivID == civID) {
                return (PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(i);
            }
        }
        for (int i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i) {
            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(i)).iCivID == civID) {
                return (PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(i);
            }
        }
        return null;
    }

    private List<PeaceTreaty_Demands> getOpposingDemandsList(int civID) {
        for (int i = 0; i < this.peaceTreatyGD.civsDemandsDefenders.size(); ++i) {
            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsDefenders.get(i)).iCivID == civID) {
                return this.peaceTreatyGD.civsDemandsAggressors;
            }
        }
        for (int i = 0; i < this.peaceTreatyGD.civsDemandsAggressors.size(); ++i) {
            if (((PeaceTreaty_Demands)this.peaceTreatyGD.civsDemandsAggressors.get(i)).iCivID == civID) {
                return this.peaceTreatyGD.civsDemandsDefenders;
            }
        }
        return null;
    }

    private static class PendingCoreReturn {
        final int provID;
        final int loserCivID;
        final int thirdCivID;
        final int winnerCivID;
        final int createdTurn;

        PendingCoreReturn(int p, int l, int t, int w, int turn) {
            this.provID = p;
            this.loserCivID = l;
            this.thirdCivID = t;
            this.winnerCivID = w;
            this.createdTurn = turn;
        }
    }

    private static class PendingIndependentRelease {
        final int releaseCivID;
        final int loserCivID;
        final int winnerCivID;
        final List<Integer> provs;
        final int createdTurn;

        PendingIndependentRelease(int r, int l, int w, List<Integer> p, int turn) {
            this.releaseCivID = r;
            this.loserCivID = l;
            this.winnerCivID = w;
            this.provs = new ArrayList<Integer>(p);
            this.createdTurn = turn;
        }
    }

    private static class PendingFreeVassal {
        final int vassalCivID;
        final int loserCivID;
        final int winnerCivID;
        final int newLordCivID; // == vassalCivID for independence, == winnerCivID for transfer vassalage
        final int createdTurn;

        PendingFreeVassal(int v, int l, int w, int newLord, int turn) {
            this.vassalCivID = v;
            this.loserCivID = l;
            this.winnerCivID = w;
            this.newLordCivID = newLord;
            this.createdTurn = turn;
        }
    }

    private static final java.util.concurrent.CopyOnWriteArrayList<PendingCoreReturn> pendingCoreReturns = new java.util.concurrent.CopyOnWriteArrayList<PendingCoreReturn>();
    private static final java.util.concurrent.CopyOnWriteArrayList<PendingIndependentRelease> pendingIndependentReleases = new java.util.concurrent.CopyOnWriteArrayList<PendingIndependentRelease>();
    private static final java.util.concurrent.CopyOnWriteArrayList<PendingFreeVassal> pendingFreeVassals = new java.util.concurrent.CopyOnWriteArrayList<PendingFreeVassal>();
    private static volatile int lastPendingTurnSeen = -1;

    public static void queueThirdPartyCoreReturn(int pID, int loserCivID, int thirdCivID, int winnerCivID) {
        pendingCoreReturns.add(new PendingCoreReturn(pID, loserCivID, thirdCivID, winnerCivID, age.of.civilizations2.jakowski.lukasz.GameCalendar.TURNID));
    }

    public static void removePendingCoreReturn(int pID) {
        for (PendingCoreReturn e : pendingCoreReturns) {
            if (e.provID == pID) pendingCoreReturns.remove(e);
        }
    }

    public static boolean isPendingFreeVassal(int vassalCivID) {
        for (PendingFreeVassal fv : pendingFreeVassals) {
            if (fv.vassalCivID == vassalCivID) return true;
        }
        return false;
    }

    public static boolean isPendingVassalFreed(int vassalCivID) {
        for (PendingFreeVassal fv : pendingFreeVassals) {
            if (fv.vassalCivID == vassalCivID && fv.newLordCivID <= 0) return true;
        }
        return false;
    }

    public static boolean isPendingVassalTransferred(int vassalCivID) {
        for (PendingFreeVassal fv : pendingFreeVassals) {
            if (fv.vassalCivID == vassalCivID && fv.newLordCivID > 0) return true;
        }
        return false;
    }

    public static boolean isPendingIndependentRelease(int releaseCivID) {
        for (PendingIndependentRelease ir : pendingIndependentReleases) {
            if (ir.releaseCivID == releaseCivID) return true;
        }
        return false;
    }

    public static void queueIndependentRelease(int releaseCivID, int loserCivID, int winnerCivID, List<Integer> provs) {
        pendingIndependentReleases.add(new PendingIndependentRelease(releaseCivID, loserCivID, winnerCivID, provs, age.of.civilizations2.jakowski.lukasz.GameCalendar.TURNID));
    }

    public static void cancelIndependentRelease(int releaseCivID) {
        for (PendingIndependentRelease ir : pendingIndependentReleases) {
            if (ir.releaseCivID == releaseCivID) pendingIndependentReleases.remove(ir);
        }
    }

    public static void queueFreeVassal(int vassalCivID, int loserCivID, int winnerCivID) {
        pendingFreeVassals.add(new PendingFreeVassal(vassalCivID, loserCivID, winnerCivID, vassalCivID, age.of.civilizations2.jakowski.lukasz.GameCalendar.TURNID));
    }

    public static void queueTransferVassal(int vassalCivID, int loserCivID, int winnerCivID) {
        pendingFreeVassals.add(new PendingFreeVassal(vassalCivID, loserCivID, winnerCivID, winnerCivID, age.of.civilizations2.jakowski.lukasz.GameCalendar.TURNID));
    }

    public static void cancelFreeVassal(int vassalCivID) {
        for (PendingFreeVassal fv : pendingFreeVassals) {
            if (fv.vassalCivID == vassalCivID) pendingFreeVassals.remove(fv);
        }
    }

    public static void clearPendingExtrasForWinner(int winnerCivID) {
        for (PendingCoreReturn e : pendingCoreReturns) {
            if (e.winnerCivID == winnerCivID) pendingCoreReturns.remove(e);
        }
        for (PendingIndependentRelease ir : pendingIndependentReleases) {
            if (ir.winnerCivID == winnerCivID) pendingIndependentReleases.remove(ir);
        }
        for (PendingFreeVassal fv : pendingFreeVassals) {
            if (fv.winnerCivID == winnerCivID) pendingFreeVassals.remove(fv);
        }
    }

    public static void processPendingCoreReturns() {
        try {
            if (CFG.core == null) return;
            int turn = age.of.civilizations2.jakowski.lukasz.GameCalendar.TURNID;
            if (lastPendingTurnSeen > 0 && turn < lastPendingTurnSeen) {
                pendingCoreReturns.clear();
                pendingIndependentReleases.clear();
                pendingFreeVassals.clear();
            }
            lastPendingTurnSeen = turn;

            for (PendingFreeVassal fv : pendingFreeVassals) {
                if (turn - fv.createdTurn > 15) {
                    pendingFreeVassals.remove(fv);
                    continue;
                }
                if (fv.vassalCivID <= 0 || fv.vassalCivID >= CFG.core.getCivsSize() || CFG.core.getCiv(fv.vassalCivID) == null
                        || CFG.core.getCiv(fv.vassalCivID).getNumOfProvs() <= 0) {
                    pendingFreeVassals.remove(fv);
                    continue;
                }
                if (!CFG.core.getCivsAtWar(fv.winnerCivID, fv.loserCivID)) {
                    if (CFG.core.getCiv(fv.vassalCivID).getPuppetOfCiv() == fv.loserCivID) {
                        if (CFG.core.getCiv(fv.loserCivID) != null) {
                            CFG.core.getCiv(fv.loserCivID).removeVassalN(fv.vassalCivID);
                        }
                        if (fv.newLordCivID == fv.winnerCivID && fv.winnerCivID > 0) {
                            CFG.core.getCiv(fv.vassalCivID).setPuppetOfCivId(fv.winnerCivID);
                            age.of.civilizations2.jakowski.lukasz.Menus.Vassal.VassalManager.registerVassalStart(fv.vassalCivID, fv.winnerCivID);
                            age.of.civilizations2.jakowski.lukasz.Menus.Vassal.VassalManager.syncVassalWithLord(fv.winnerCivID, fv.vassalCivID);
                        } else {
                            CFG.core.getCiv(fv.vassalCivID).setPuppetOfCivId(fv.vassalCivID);
                            age.of.civilizations2.jakowski.lukasz.Menus.Vassal.VassalManager.onVassalLiberated(fv.vassalCivID);
                        }
                        float rel = CFG.core.getCiv(fv.vassalCivID).getRelationD(fv.winnerCivID);
                        CFG.core.getCiv(fv.vassalCivID).setRelationD(fv.winnerCivID, Math.min(100.0f, rel + 35.0f));
                    }
                    pendingFreeVassals.remove(fv);
                }
            }

            for (PendingIndependentRelease ir : pendingIndependentReleases) {
                if (turn - ir.createdTurn > 15) {
                    pendingIndependentReleases.remove(ir);
                    continue;
                }
                if (ir.releaseCivID <= 0 || ir.releaseCivID >= CFG.core.getCivsSize() || CFG.core.getCiv(ir.releaseCivID) == null) {
                    pendingIndependentReleases.remove(ir);
                    continue;
                }
                if (!CFG.core.getCivsAtWar(ir.winnerCivID, ir.loserCivID)) {
                    int moved = 0;
                    for (Integer pID : ir.provs) {
                        if (pID < 0 || pID >= CFG.core.getProvinSize() || CFG.core.getProv(pID) == null) continue;
                        if (CFG.core.getProv(pID).getTrueOwnerOfProv() == ir.loserCivID && !CFG.core.getProv(pID).isOccupied()) {
                            int loserArmy = CFG.core.getProv(pID).getArmyCivID1(ir.loserCivID);
                            if (loserArmy > 0) CFG.core.getProv(pID).updateArmy4(ir.loserCivID, 0);
                            CFG.core.getProv(pID).setTrueOwnerOfProv(ir.releaseCivID);
                            CFG.core.getProv(pID).setCivId(ir.releaseCivID, false);
                            CFG.core.getProv(pID).setRevRisk(0.0f);
                            moved++;
                        }
                    }
                    if (moved > 0) {
                        CFG.core.getCiv(ir.releaseCivID).setPuppetOfCivId(ir.releaseCivID);
                        if (CFG.core.getCiv(ir.releaseCivID).getCapitalProvID() < 0
                                || CFG.core.getProv(CFG.core.getCiv(ir.releaseCivID).getCapitalProvID()) == null
                                || CFG.core.getProv(CFG.core.getCiv(ir.releaseCivID).getCapitalProvID()).getCivId() != ir.releaseCivID) {
                            int cap = CFG.core.getCiv(ir.releaseCivID).getProvID(0);
                            if (cap >= 0) {
                                CFG.core.getCiv(ir.releaseCivID).setCapitalProvID(cap);
                                CFG.core.getProv(cap).setIsCapital(true);
                            }
                        }
                        if (CFG.core.getCiv(ir.loserCivID) != null) {
                            int lCap = CFG.core.getCiv(ir.loserCivID).getCapitalProvID();
                            if (lCap < 0 || CFG.core.getProv(lCap) == null || CFG.core.getProv(lCap).getCivId() != ir.loserCivID) {
                                int newCap = CFG.core.getCiv(ir.loserCivID).getProvID(0);
                                if (newCap >= 0) CFG.core.getCiv(ir.loserCivID).setCapitalProvID(newCap);
                            }
                            CFG.core.getCiv(ir.loserCivID).updateNumberOfUnits();
                            CFG.core.buildCivilizationRegions(ir.loserCivID);
                            CFG.core.buildCivilizationsRegions_TextOver(ir.loserCivID);
                        }
                        CFG.core.getCiv(ir.releaseCivID).updateNumberOfUnits();
                        CFG.core.buildCivilizationRegions(ir.releaseCivID);
                        CFG.core.buildCivilizationsRegions_TextOver(ir.releaseCivID);
                        float rel = CFG.core.getCiv(ir.releaseCivID).getRelationD(ir.winnerCivID);
                        CFG.core.getCiv(ir.releaseCivID).setRelationD(ir.winnerCivID, Math.min(100.0f, rel + 35.0f));
                    }
                    pendingIndependentReleases.remove(ir);
                }
            }

            if (pendingCoreReturns.isEmpty()) return;
            for (PendingCoreReturn entry : pendingCoreReturns) {
                if (turn - entry.createdTurn > 15) {
                    pendingCoreReturns.remove(entry);
                    continue;
                }
                if (entry.provID < 0 || entry.provID >= CFG.core.getProvinSize() || CFG.core.getProv(entry.provID) == null) {
                    pendingCoreReturns.remove(entry);
                    continue;
                }
                if (entry.thirdCivID <= 0 || entry.thirdCivID >= CFG.core.getCivsSize() || CFG.core.getCiv(entry.thirdCivID) == null
                        || CFG.core.getCiv(entry.thirdCivID).getNumOfProvs() <= 0) {
                    pendingCoreReturns.remove(entry);
                    continue;
                }
                if (CFG.core.getProv(entry.provID).getTrueOwnerOfProv() == entry.loserCivID
                        && !CFG.core.getProv(entry.provID).isOccupied()
                        && !CFG.core.getCivsAtWar(entry.winnerCivID, entry.loserCivID)) {
                    int loserArmy = CFG.core.getProv(entry.provID).getArmyCivID1(entry.loserCivID);
                    if (loserArmy > 0) {
                        CFG.core.getProv(entry.provID).updateArmy4(entry.loserCivID, 0);
                    }
                    CFG.core.getProv(entry.provID).setTrueOwnerOfProv(entry.thirdCivID);
                    CFG.core.getProv(entry.provID).setCivId(entry.thirdCivID, false);
                    CFG.core.getProv(entry.provID).setRevRisk(0.0f);
                    if (CFG.core.getCiv(entry.loserCivID) != null
                            && CFG.core.getCiv(entry.loserCivID).getCapitalProvID() == entry.provID) {
                        int newCap = -1;
                        for (int p = 0; p < CFG.core.getProvinSize(); p++) {
                            if (CFG.core.getProv(p) != null && CFG.core.getProv(p).getCivId() == entry.loserCivID) {
                                newCap = p;
                                break;
                            }
                        }
                        CFG.core.getCiv(entry.loserCivID).setCapitalProvID(newCap);
                    }
                    if (CFG.core.getCiv(entry.loserCivID) != null) {
                        CFG.core.getCiv(entry.loserCivID).updateNumberOfUnits();
                    }
                    CFG.core.getCiv(entry.thirdCivID).updateNumberOfUnits();
                    float rel = CFG.core.getCiv(entry.thirdCivID).getRelationD(entry.winnerCivID);
                    CFG.core.getCiv(entry.thirdCivID).setRelationD(entry.winnerCivID, Math.min(100.0f, rel + 25.0f));
                    CFG.core.buildCivilizationRegions(entry.loserCivID);
                    CFG.core.buildCivilizationRegions(entry.thirdCivID);
                    CFG.core.buildCivilizationsRegions_TextOver(entry.loserCivID);
                    CFG.core.buildCivilizationsRegions_TextOver(entry.thirdCivID);
                    pendingCoreReturns.remove(entry);
                }
            }
        } catch (Exception ignored) {
        }
    }

    // ---------------------------------------------------------------------
    // Вимоги ШІ до гравця: перегляд та відхилення перед підписанням миру
    // ---------------------------------------------------------------------

    public static final int CLAIM_PROVINCE = 0;
    public static final int CLAIM_VASSALIZE = 1;
    public static final int CLAIM_REPARATIONS = 2;
    public static final int CLAIM_GOVERNMENT = 3;
    public static final int CLAIM_RELIGION = 4;
    /** Нова держава-васал ворога, створена з ваших земель (provID = ID створюваної цивілізації). */
    public static final int CLAIM_RELEASE = 5;

    public static class AIClaim {
        public final int type;
        public final int aiCivID;
        public final int victimCivID;
        public final int provID;

        AIClaim(int type, int aiCivID, int victimCivID, int provID) {
            this.type = type;
            this.aiCivID = aiCivID;
            this.victimCivID = victimCivID;
            this.provID = provID;
        }
    }

    /** Усе, що ворожі (не-гравцеві) цивілізації зараз вимагають від сторони гравця в цьому договорі. */
    public final List<AIClaim> getAIClaimsAgainst(int playerCivID) {
        List<AIClaim> out = new ArrayList<AIClaim>();
        try {
            List<PeaceTreaty_Demands> opp = this.getOpposingDemandsList(playerCivID);
            if (opp == null) return out;
            List<PeaceTreaty_Demands> own = (opp == this.peaceTreatyGD.civsDemandsAggressors)
                    ? this.peaceTreatyGD.civsDemandsDefenders : this.peaceTreatyGD.civsDemandsAggressors;
            java.util.HashSet<Integer> aiSide = new java.util.HashSet<Integer>();
            for (PeaceTreaty_Demands d : opp) {
                if (d != null) aiSide.add(d.iCivID);
            }
            java.util.HashSet<Integer> releaseProvs = new java.util.HashSet<Integer>();

            for (PeaceTreaty_Demands d : opp) {
                if (d == null || d.iCivID <= 0 || CFG.core.getCiv(d.iCivID).getIsPlayer()) continue;
                for (PeaceTreaty_Demands e : own) {
                    if (e == null) continue;
                    if (e.iWillBecomeVassalOfCivID == d.iCivID) out.add(new AIClaim(CLAIM_VASSALIZE, d.iCivID, e.iCivID, -1));
                    if (e.iPaysWarReparationsToCivID == d.iCivID) out.add(new AIClaim(CLAIM_REPARATIONS, d.iCivID, e.iCivID, -1));
                    if (e.changeGovernmentTypeToCivID == d.iCivID) out.add(new AIClaim(CLAIM_GOVERNMENT, d.iCivID, e.iCivID, -1));
                    if (e.changeReligionToCivID == d.iCivID) out.add(new AIClaim(CLAIM_RELIGION, d.iCivID, e.iCivID, -1));
                    if (e.lReleasableCivs != null) {
                        for (PeaceTreaty_ReleaseableVassals rv : e.lReleasableCivs) {
                            if (rv != null && rv.iReleasesToCivID == d.iCivID) {
                                out.add(new AIClaim(CLAIM_RELEASE, d.iCivID, e.iCivID, rv.iCivID));
                                if (rv.lProvinces != null) releaseProvs.addAll(rv.lProvinces);
                            }
                        }
                    }
                }
            }

            // Усі провінції, які ШІ-сторона забирає (собі, у нові держави або третім країнам за ядра)
            for (int pID = 0; pID < this.drawProvOwners.size(); pID++) {
                int taker = this.drawProvOwners.get(pID).isTaken;
                if (taker <= 0 || !aiSide.contains(taker) || CFG.core.getCiv(taker).getIsPlayer()) continue;
                if (releaseProvs.contains(pID) || CFG.core.getProv(pID) == null) continue;
                int tOwner = CFG.core.getProv(pID).getTrueOwnerOfProv();
                if (tOwner <= 0 || aiSide.contains(tOwner)) continue;
                out.add(new AIClaim(CLAIM_PROVINCE, taker, tOwner, pID));
            }
        } catch (Exception ex) {
            CFG.exceptionStack((Throwable)ex);
        }
        return out;
    }

    /** Відхиляє вимогу ШІ: прибирає її з договору і забороняє ШІ вимагати це знову. Решту очок ШІ втрачає. */
    public final boolean vetoAIClaim(AIClaim c) {
        try {
            if (c == null) return false;
            PeaceTreaty_Demands aiD = this.getDemandsObj(c.aiCivID);
            switch (c.type) {
                case CLAIM_PROVINCE: {
                    int pID = c.provID;
                    aiD.removeDemandOnProvince(pID);
                    this.drawProvOwners.get(pID).isTaken = -1;
                    this.drawProvOwners.get(pID).iCivID = CFG.core.getProv(pID).getTrueOwnerOfProv();
                    aiD.iVictoryPointsLeft += this.drawProvOwners.get(pID).iProvinceValue;
                    this.addProvincesLeftToTake(pID);
                    removePendingCoreReturn(pID);
                    this.vetoedProvs.add(pID);
                    break;
                }
                case CLAIM_VASSALIZE:
                    this.takeVassalize(c.victimCivID, c.aiCivID, c.aiCivID);
                    this.vetoedDemands.add("V:" + c.victimCivID);
                    break;
                case CLAIM_REPARATIONS:
                    this.takeWarReparations(c.victimCivID, c.aiCivID, c.aiCivID);
                    this.vetoedDemands.add("R:" + c.victimCivID);
                    break;
                case CLAIM_RELEASE:
                    this.takeReleaseVassal(c.victimCivID, c.provID, c.aiCivID, c.aiCivID);
                    this.vetoedDemands.add("L:" + c.provID);
                    break;
                case CLAIM_GOVERNMENT:
                    this.takeGovernment(c.victimCivID, c.aiCivID, c.aiCivID);
                    break;
                case CLAIM_RELIGION:
                    this.takeReligion(c.victimCivID, c.aiCivID, c.aiCivID);
                    break;
                default:
                    return false;
            }
            // ШІ відмовився від вимоги — залишок його очок не перекидається на інші вимоги до вас
            if (aiD != null) aiD.iVictoryPointsLeft = 0;
            return true;
        } catch (Exception ex) {
            CFG.exceptionStack((Throwable)ex);
            return false;
        }
    }

    public final boolean vetoAllAIClaims(int playerCivID) {
        boolean any = false;
        for (int guard = 0; guard < 500; guard++) {
            List<AIClaim> claims = this.getAIClaimsAgainst(playerCivID);
            if (claims.isEmpty()) break;
            if (!this.vetoAIClaim(claims.get(0))) break;
            any = true;
        }
        return any;
    }

    public final int getAIClaimCost(AIClaim c) {
        try {
            if (c.type == CLAIM_PROVINCE) return this.drawProvOwners.get(c.provID).iProvinceValue;
            if (c.type == CLAIM_VASSALIZE) return this.getVassalization_Cost(c.victimCivID);
            if (c.type == CLAIM_REPARATIONS) return this.getWarReparation_Cost(c.victimCivID);
            if (c.type == CLAIM_RELEASE) {
                PeaceTreaty_Demands e = this.getDemandsObj(c.victimCivID);
                if (e != null) {
                    for (PeaceTreaty_ReleaseableVassals rv : e.lReleasableCivs) {
                        if (rv != null && rv.iCivID == c.provID) return rv.getScoreValue();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return 0;
    }

    private boolean tryReturnThirdPartyCore(int winnerCivID, int pointsLeft) {
        try {
            PeaceTreaty_Demands winDemands = this.getDemandsObj(winnerCivID);
            List<PeaceTreaty_Demands> opp = this.getOpposingDemandsList(winnerCivID);
            if (winDemands == null || opp == null || pointsLeft <= 0) return false;
            java.util.HashSet<Integer> oppCivs = new java.util.HashSet<Integer>();
            for (int k = 0; k < opp.size(); k++) {
                if (opp.get(k) != null) oppCivs.add(opp.get(k).iCivID);
            }
            for (int i = 0; i < this.provsLeftToTake.size(); i++) {
                int pID = this.provsLeftToTake.get(i);
                if (pID < 0 || pID >= this.drawProvOwners.size() || CFG.core.getProv(pID) == null) continue;
                int cost = this.drawProvOwners.get(pID).iProvinceValue;
                if (cost <= 0 || pointsLeft < cost) continue;
                int loserCivID = CFG.core.getProv(pID).getTrueOwnerOfProv();
                if (loserCivID <= 0 || loserCivID == winnerCivID || !oppCivs.contains(loserCivID)) continue;
                if (this.vetoedProvs.contains(pID)) continue;
                if (CFG.core.getProv(pID).getCores() == null) continue;
                int cSize = CFG.core.getProv(pID).getCores().getCivsSize();
                for (int c = 0; c < cSize; c++) {
                    int thirdCiv = CFG.core.getProv(pID).getCores().getCivID(c);
                    if (thirdCiv > 0 && thirdCiv != winnerCivID && thirdCiv != loserCivID && !oppCivs.contains(thirdCiv)
                            && thirdCiv < CFG.core.getCivsSize() && CFG.core.getCiv(thirdCiv) != null
                            && CFG.core.getCiv(thirdCiv).getNumOfProvs() > 0
                            && !CFG.core.getCivsAtWar(winnerCivID, thirdCiv)
                            && CFG.core.getCiv(winnerCivID).getRelationD(thirdCiv) >= -20.0f) {
                        winDemands.iVictoryPointsLeft -= cost;
                        this.drawProvOwners.get(pID).isTaken = winnerCivID;
                        this.drawProvOwners.get(pID).iCivID = thirdCiv;
                        this.removeProvincesLeftToTake(pID);
                        pendingCoreReturns.add(new PendingCoreReturn(pID, loserCivID, thirdCiv, winnerCivID, age.of.civilizations2.jakowski.lukasz.GameCalendar.TURNID));
                        return true;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private boolean tryReleaseConqueredVassal(int winnerCivID, int pointsLeft) {
        try {
            List<PeaceTreaty_Demands> opp = this.getOpposingDemandsList(winnerCivID);
            if (opp == null) return false;
            for (int i = 0; i < opp.size(); i++) {
                PeaceTreaty_Demands loserD = opp.get(i);
                if (loserD == null || loserD.lReleasableCivs == null) continue;
                for (int j = 0; j < loserD.lReleasableCivs.size(); j++) {
                    PeaceTreaty_ReleaseableVassals rv = loserD.lReleasableCivs.get(j);
                    if (rv != null && rv.iReleasesToCivID <= 0 && rv.getScoreValue() <= pointsLeft && !this.vetoedDemands.contains("L:" + rv.iCivID)) {
                        int res = this.takeReleaseVassal(loserD.iCivID, rv.iCivID, winnerCivID, winnerCivID);
                        if (res == winnerCivID) {
                            return true;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private boolean tryTakeWarReparations(int winnerCivID, int pointsLeft) {
        try {
            List<PeaceTreaty_Demands> opp = this.getOpposingDemandsList(winnerCivID);
            if (opp == null) return false;
            for (int i = 0; i < opp.size(); i++) {
                PeaceTreaty_Demands loserD = opp.get(i);
                if (loserD != null && loserD.iPaysWarReparationsToCivID <= 0 && !this.vetoedDemands.contains("R:" + loserD.iCivID)) {
                    int cost = this.getWarReparation_Cost(loserD.iCivID);
                    if (pointsLeft >= cost) {
                        int res = this.takeWarReparations(loserD.iCivID, winnerCivID, winnerCivID);
                        if (res == winnerCivID) {
                            return true;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    /**
     * Повертає список тегів формованих держав гравця, провінції яких є серед доступних у цьому мирному договорі.
     */
    public final List<String> getAvailableFormableTags(int playerCivID) {
        List<String> result = new ArrayList<String>();
        synchronized (AIGoalManager.FORMABLE_DATA_LOCK) {
            age.of.civilizations2.jakowski.lukasz.FormableCivs_GameData prevData = CFG.formableCivs_GameData;
            try {
                if (CFG.core == null || playerCivID <= 0 || playerCivID >= CFG.core.getCivsSize()) return result;
                int tagsCount = CFG.core.getCiv(playerCivID).getTagsCanFormCSize();
                if (tagsCount <= 0 || this.provsLeftToTake.isEmpty()) return result;

                java.util.HashSet<Integer> availableSet = new java.util.HashSet<Integer>(this.provsLeftToTake);
                for (int t = 0; t < tagsCount; t++) {
                    String tag = CFG.core.getCiv(playerCivID).getTagsCanFormC(t);
                    if (!CFG.doesNotExists_FormableCiv(tag)) continue;
                    CFG.loadFormableCiv_GameData(tag);
                    if (CFG.formableCivs_GameData == null) continue;
                    int fSize = CFG.formableCivs_GameData.getProvincesSize();
                    for (int i = 0; i < fSize; i++) {
                        int pID = CFG.formableCivs_GameData.getProvinceID(i);
                        if (availableSet.contains(pID) && pID >= 0 && pID < this.drawProvOwners.size() && this.drawProvOwners.get(pID).isTaken <= 0) {
                            result.add(tag);
                            break;
                        }
                    }
                }
            } catch (Exception ignored) {
            } finally {
                CFG.formableCivs_GameData = prevData;
            }
        }
        return result;
    }

    /**
     * Виділяє в мирному договорі всі доступні провінції, потрібні для формування вказаної цивілізації
     * (у межах наявних очок перемоги гравця).
     */
    public final int takeFormableProvinces(int playerCivID, String formTag) {
        int count = 0;
        synchronized (AIGoalManager.FORMABLE_DATA_LOCK) {
            age.of.civilizations2.jakowski.lukasz.FormableCivs_GameData prevData = CFG.formableCivs_GameData;
            try {
                if (CFG.core == null || playerCivID <= 0 || formTag == null || formTag.isEmpty()) return 0;
                CFG.loadFormableCiv_GameData(formTag);
                if (CFG.formableCivs_GameData == null) return 0;

                java.util.HashSet<Integer> needed = new java.util.HashSet<Integer>();
                int fSize = CFG.formableCivs_GameData.getProvincesSize();
                for (int i = 0; i < fSize; i++) {
                    needed.add(CFG.formableCivs_GameData.getProvinceID(i));
                }

                List<Integer> candidates = new ArrayList<Integer>();
                for (int i = 0; i < this.provsLeftToTake.size(); i++) {
                    int pID = this.provsLeftToTake.get(i);
                    if (needed.contains(pID) && pID >= 0 && pID < this.drawProvOwners.size() && this.drawProvOwners.get(pID).isTaken <= 0) {
                        candidates.add(pID);
                    }
                }

                for (int pID : candidates) {
                    if (pID >= 0 && pID < this.drawProvOwners.size() && this.drawProvOwners.get(pID).isTaken <= 0) {
                        if (this.takeProvince(pID, playerCivID, playerCivID)) {
                            count++;
                        }
                    }
                }
            } catch (Exception ex) {
                CFG.exceptionStack((Throwable)ex);
            } finally {
                CFG.formableCivs_GameData = prevData;
            }
        }
        return count;
    }

    public static class WarExhaustionResult {
        public boolean willAccept;
        public int score;
        public String summary;
        public String breakdown;
    }

    /**
     * Оцінює готовність ворога до миру на основі реальної втоми від війни:
     * втрати територій (%), військових втрат, внутрішньої втоми/нестабільності,
     * стану економіки/казни та співвідношення військових сил (без лічильника ходів!).
     */
    public static WarExhaustionResult evaluateWarExhaustion(int warID, boolean playerIsDefender, PeaceTreaty_GameData ptGD, boolean isUkr) {
        WarExhaustionResult res = new WarExhaustionResult();
        try {
            if (CFG.core == null || warID < 0 || warID >= CFG.core.getWarsSize() || CFG.core.getWar(warID) == null) {
                res.willAccept = false;
                res.score = 0;
                res.summary = isUkr ? "Прогноз: невідомо" : "Forecast: unknown";
                res.breakdown = "";
                return res;
            }
            age.of.civilizations2.jakowski.lukasz.War_GameData war = CFG.core.getWar(warID);

            int enemyProvs = 0;
            int enemyOccProvs = 0;
            int enemyLeaderID = -1;
            int enemyLeaderProvs = 0;
            int enemyLeaderOcc = 0;
            long enemyPop = 0L;
            long enemyGold = 0L;
            double enemyPow = 0.0;
            double playerPow = 0.0;
            int wearinessSum = 0;
            int enemyCivCount = 0;
            int highUnrestProvs = 0;

            int unitCost = Math.max(1, GameValues.gvArmyRecruit.COST_OF_RECRUIT_ARMY_GOLD_PER_UNIT);
            java.util.HashSet<Integer> enemySet = new java.util.HashSet<Integer>();

            int eSize = playerIsDefender ? war.getAggressorsSize() : war.getDefendersSize();
            for (int i = 0; i < eSize; i++) {
                int cID = playerIsDefender ? war.getAggressorID(i).getCivID() : war.getDefenderID(i).getCivID();
                if (cID <= 0 || cID >= CFG.core.getCivsSize() || CFG.core.getCiv(cID) == null) continue;
                if (i == 0) enemyLeaderID = cID;
                enemySet.add(cID);
                enemyCivCount++;
                int nProvs = CFG.core.getCiv(cID).getNumOfProvs();
                long g = CFG.core.getCiv(cID).getGold();
                enemyGold += g;
                enemyPow += Math.max(0L, g) / (double) unitCost + CFG.core.getCiv(cID).getNumberOfUnits() + nProvs;
                wearinessSum += EmpireStabilityManager.getWarWeariness(cID);
            }

            int totalMapProvs = CFG.core.getProvinSize();
            for (int pID = 0; pID < totalMapProvs; pID++) {
                if (CFG.core.getProv(pID) == null) continue;
                int trueOwner = CFG.core.getProv(pID).getTrueOwnerOfProv();
                if (!enemySet.contains(trueOwner)) continue;
                enemyProvs++;
                boolean occ = CFG.core.getProv(pID).isOccupied() || CFG.core.getProv(pID).getCivId() != trueOwner;
                if (occ) enemyOccProvs++;
                if (trueOwner == enemyLeaderID) {
                    enemyLeaderProvs++;
                    if (occ) enemyLeaderOcc++;
                }
                try {
                    enemyPop += Math.max(100, CFG.core.getProv(pID).getPop().getPops());
                } catch (Exception ignored) {
                }
                if (CFG.core.getProv(pID).getRevRisk() >= 0.35f || CFG.core.getProv(pID).getHappi() < 0.45f) {
                    highUnrestProvs++;
                }
            }

            int pSize = playerIsDefender ? war.getDefendersSize() : war.getAggressorsSize();
            for (int i = 0; i < pSize; i++) {
                int cID = playerIsDefender ? war.getDefenderID(i).getCivID() : war.getAggressorID(i).getCivID();
                if (cID <= 0 || cID >= CFG.core.getCivsSize() || CFG.core.getCiv(cID) == null) continue;
                playerPow += Math.max(0L, CFG.core.getCiv(cID).getGold()) / (double) unitCost
                        + CFG.core.getCiv(cID).getNumberOfUnits() + CFG.core.getCiv(cID).getNumOfProvs();
            }

            float occRatio = enemyOccProvs / (float) Math.max(1, enemyProvs);
            float leaderOccRatio = enemyLeaderOcc / (float) Math.max(1, enemyLeaderProvs);

            // 1. Втрачені/окуповані території (0..40)
            int occScore = Math.min(40, Math.round(Math.max(occRatio, leaderOccRatio * 0.95f) * 52.0f));

            // 2. Внутрішня втома та нестабільність (0..22)
            float avgWeariness = wearinessSum / (float) Math.max(1, enemyCivCount);
            float unrestRatio = highUnrestProvs / (float) Math.max(1, enemyProvs);
            int wearinessScore = Math.min(22, Math.round(avgWeariness * 0.18f + unrestRatio * 24.0f));

            // 3. Втрати армії та населення у війні (0..16)
            int enemyCas = playerIsDefender ? war.getCasualties_Aggressors() : war.getCasualties_Defenders();
            int playerCas = playerIsDefender ? war.getCasualties_Defenders() : war.getCasualties_Aggressors();
            float popLossRatio = enemyCas / (float) Math.max(10000L, enemyPop);
            float casRatioVsPlayer = enemyCas / (float) Math.max(500, playerCas);
            int casScore = Math.min(16, Math.round(popLossRatio * 180.0f + Math.max(0.0f, casRatioVsPlayer - 1.0f) * 5.0f));

            // 4. Стан казни / економіки (0..12)
            int econScore = 0;
            if (enemyGold < 0L) {
                econScore = 12;
            } else if (enemyGold < (long) enemyProvs * 15L) {
                econScore = 7;
            } else if (enemyGold < (long) enemyProvs * 35L) {
                econScore = 3;
            }

            // 5. Співвідношення військових сил (-15..20)
            int powScore = 0;
            double ratio = playerPow / Math.max(1.0, enemyPow);
            if (ratio >= 2.0) powScore = 20;
            else if (ratio >= 1.35) powScore = 12;
            else if (ratio >= 1.05) powScore = 5;
            else if (ratio < 0.6 && occRatio < 0.20f) powScore = -15;

            int total = Math.max(0, Math.min(100, occScore + wearinessScore + casScore + econScore + powScore));
            boolean capitulated = (leaderOccRatio >= 0.75f || occRatio >= 0.75f);
            res.score = capitulated ? Math.max(total, 85) : total;
            res.willAccept = capitulated || total >= 55;

            if (res.willAccept) {
                res.summary = isUkr
                        ? ("Прогноз: ПРИЙМЕ мир (втома " + res.score + "%)")
                        : ("Forecast: WILL ACCEPT (exhaustion " + res.score + "%)");
            } else {
                res.summary = isUkr
                        ? ("Прогноз: ВІДХИЛИТЬ (втома " + res.score + "% / 55%)")
                        : ("Forecast: WILL REJECT (exhaustion " + res.score + "% / 55%)");
            }

            int occPct = Math.round(occRatio * 100.0f);
            int wVal = Math.round(avgWeariness);
            if (isUkr) {
                res.breakdown = "Окуповано: " + occPct + "% | Втома: " + wVal
                        + " | Втрати: " + CFG.getNumberWthSpaces("" + enemyCas)
                        + " | Казна: " + CFG.getNumberWthSpaces("" + enemyGold);
            } else {
                res.breakdown = "Occupied: " + occPct + "% | Weariness: " + wVal
                        + " | Casualties: " + CFG.getNumberWthSpaces("" + enemyCas)
                        + " | Treasury: " + CFG.getNumberWthSpaces("" + enemyGold);
            }
        } catch (Exception ex) {
            CFG.exceptionStack((Throwable)ex);
        }
        return res;
    }

    /**
     * Обробляє надіслані мирні договори від гравця за реальною втомою від війни
     * (окуповані землі, втрати, економіка, внутрішня нестабільність та баланс сил).
     */
    public static void processPendingPeaceTreatiesByExhaustion() {
        try {
            if (CFG.core == null || CFG.core.lPeaceTreaties == null || CFG.core.lPeaceTreaties.isEmpty()) return;
            List<PeaceTreaty_GameData_MessageData> snapshot = new ArrayList<PeaceTreaty_GameData_MessageData>(CFG.core.lPeaceTreaties);
            for (PeaceTreaty_GameData_MessageData md : snapshot) {
                if (md == null || md.peaceTreaty_GameData == null) continue;
                PeaceTreaty_GameData ptGD = md.peaceTreaty_GameData;
                if (ptGD.iWarID < 0 || ptGD.iWarID >= CFG.core.getWarsSize() || CFG.core.getWar(ptGD.iWarID) == null) continue;

                boolean playerAcceptedDef = false;
                boolean playerAcceptedAgg = false;
                if (ptGD.civsDemandsDefenders != null) {
                    for (PeaceTreaty_Demands d : ptGD.civsDemandsDefenders) {
                        if (d != null && d.peaceTreatyAccepted && d.iCivID > 0 && d.iCivID < CFG.core.getCivsSize() && CFG.core.getCiv(d.iCivID).getIsPlayer()) {
                            playerAcceptedDef = true;
                            break;
                        }
                    }
                }
                if (ptGD.civsDemandsAggressors != null) {
                    for (PeaceTreaty_Demands d : ptGD.civsDemandsAggressors) {
                        if (d != null && d.peaceTreatyAccepted && d.iCivID > 0 && d.iCivID < CFG.core.getCivsSize() && CFG.core.getCiv(d.iCivID).getIsPlayer()) {
                            playerAcceptedAgg = true;
                            break;
                        }
                    }
                }
                if (!playerAcceptedDef && !playerAcceptedAgg) continue;

                if (playerAcceptedDef && ptGD.civsDemandsAggressors != null) {
                    WarExhaustionResult res = evaluateWarExhaustion(ptGD.iWarID, true, ptGD, false);
                    for (PeaceTreaty_Demands d : new ArrayList<PeaceTreaty_Demands>(ptGD.civsDemandsAggressors)) {
                        if (d == null || d.peaceTreatyAccepted || d.iCivID <= 0 || d.iCivID >= CFG.core.getCivsSize()) continue;
                        if (CFG.core.getCiv(d.iCivID).getIsPlayer()) continue;
                        if (res.willAccept) {
                            age.of.civilizations2.jakowski.lukasz.GameManager.acceptPeaceTreaty(d.iCivID, md.PEACE_TREATY_TAG, false);
                        } else {
                            age.of.civilizations2.jakowski.lukasz.GameManager.declinePeaceTreaty(d.iCivID, md.PEACE_TREATY_TAG);
                        }
                    }
                }
                if (playerAcceptedAgg && ptGD.civsDemandsDefenders != null) {
                    WarExhaustionResult res = evaluateWarExhaustion(ptGD.iWarID, false, ptGD, false);
                    for (PeaceTreaty_Demands d : new ArrayList<PeaceTreaty_Demands>(ptGD.civsDemandsDefenders)) {
                        if (d == null || d.peaceTreatyAccepted || d.iCivID <= 0 || d.iCivID >= CFG.core.getCivsSize()) continue;
                        if (CFG.core.getCiv(d.iCivID).getIsPlayer()) continue;
                        if (res.willAccept) {
                            age.of.civilizations2.jakowski.lukasz.GameManager.acceptPeaceTreaty(d.iCivID, md.PEACE_TREATY_TAG, false);
                        } else {
                            age.of.civilizations2.jakowski.lukasz.GameManager.declinePeaceTreaty(d.iCivID, md.PEACE_TREATY_TAG);
                        }
                    }
                }
            }
        } catch (Exception ex) {
            CFG.exceptionStack((Throwable)ex);
        }
    }
}
