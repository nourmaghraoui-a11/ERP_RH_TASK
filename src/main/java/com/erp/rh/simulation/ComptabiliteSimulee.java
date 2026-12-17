package com.erp.rh.simulation;

import com.erp.rh.commun.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Faux module de comptabilité. Il reçoit les écritures générées par la paie, les
 * notes de frais et les engagements budgétaires de formation, et renvoie une référence
 * de pièce comptable. Quand le vrai module existera, seule cette classe sera à remplacer.
 */
@Service
public class ComptabiliteSimulee {

    public record ResultatBudgetFormation(boolean disponible, String referenceBudget, String motif) {}

    private final JournalEchangeService journal;
    private final BudgetFormationRepository budgetRepo;
    private final EngagementBudgetFormationRepository engagementRepo;
    private final BigDecimal budgetFormationDefaut;

    public ComptabiliteSimulee(
            JournalEchangeService journal,
            BudgetFormationRepository budgetRepo,
            EngagementBudgetFormationRepository engagementRepo,
            @Value("${erp.simulation.budget-formation-defaut:0}") BigDecimal budgetFormationDefaut) {
        this.journal = journal;
        this.budgetRepo = budgetRepo;
        this.engagementRepo = engagementRepo;
        this.budgetFormationDefaut = budgetFormationDefaut == null
                ? BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP)
                : budgetFormationDefaut.setScale(3, RoundingMode.HALF_UP);
    }

    public String comptabiliserPaie(Long bulletinId, Long employeId, String periode,
                                    BigDecimal salaireBrut, BigDecimal chargesPatronales, BigDecimal netAPayer) {
        String source = "BULLETIN-" + bulletinId;
        String contenu = "employe=" + employeId + "; periode=" + periode
                + "; salaire_brut=" + salaireBrut
                + "; charges_patronales=" + chargesPatronales
                + "; net_a_payer=" + netAPayer;
        return echanger("ecriture_paie", source, contenu);
    }

    public String comptabiliserNoteFrais(Long noteId, Long employeId, BigDecimal montant) {
        String source = "NOTE-FRAIS-" + noteId;
        String contenu = "employe=" + employeId + "; montant=" + montant;
        return echanger("ecriture_note_frais", source, contenu);
    }

    @Transactional
    public BudgetFormation definirBudgetFormation(int annee, BigDecimal montantAlloue) {
        if (montantAlloue == null || montantAlloue.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("Le budget formation alloué doit être positif ou nul.");
        }
        BigDecimal alloue = montantAlloue.setScale(3, RoundingMode.HALF_UP);
        BudgetFormation budget = budgetRepo.findByAnneeForUpdate(annee).orElseGet(() -> {
            BudgetFormation b = new BudgetFormation();
            b.setAnnee(annee);
            b.setMontantEngage(BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP));
            return b;
        });
        if (alloue.compareTo(budget.getMontantEngage()) < 0) {
            throw new BusinessException("Le budget alloué (" + alloue
                    + ") ne peut pas être inférieur au montant déjà engagé (" + budget.getMontantEngage() + ").");
        }
        budget.setMontantAlloue(alloue);
        return budgetRepo.save(budget);
    }

    @Transactional(readOnly = true)
    public BudgetFormation consulterBudgetFormation(int annee) {
        return budgetRepo.findById(annee).orElseGet(() -> {
            BudgetFormation b = new BudgetFormation();
            b.setAnnee(annee);
            b.setMontantAlloue(budgetFormationDefaut);
            b.setMontantEngage(BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP));
            return b;
        });
    }

    /**
     * Vérifie et engage le budget formation de façon atomique et idempotente pour une inscription.
     * L'année budgétaire est explicitement fournie par l'appelant (année de début de la formation).
     */
    @Transactional
    public ResultatBudgetFormation verifierEtEngagerBudgetFormation(
            Long inscriptionId, Long formationId, Long employeId, int anneeBudgetaire, BigDecimal cout) {
        BigDecimal montant = (cout == null ? BigDecimal.ZERO : cout).setScale(3, RoundingMode.HALF_UP);
        if (montant.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("Le coût de la formation ne peut pas être négatif.");
        }

        EngagementBudgetFormation existant = engagementRepo.findByInscriptionId(inscriptionId).orElse(null);
        if (existant != null && existant.getStatut() == StatutEngagement.ENGAGE) {
            return new ResultatBudgetFormation(true, existant.getReferenceBudget(), "Engagement déjà enregistré");
        }

        String source = "INSCRIPTION-" + inscriptionId;
        String contenu = "formation=" + formationId + "; employe=" + employeId
                + "; annee=" + anneeBudgetaire + "; montant=" + montant;
        journal.tracer(ModuleSimule.COMPTABILITE, SensEchange.ENVOI, "verifier_budget_formation", source, contenu);

        BudgetFormation budget = budgetRepo.findByAnneeForUpdate(anneeBudgetaire).orElseGet(() -> {
            BudgetFormation b = new BudgetFormation();
            b.setAnnee(anneeBudgetaire);
            b.setMontantAlloue(budgetFormationDefaut);
            b.setMontantEngage(BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP));
            return budgetRepo.save(b);
        });

        BigDecimal disponible = budget.getMontantAlloue().subtract(budget.getMontantEngage());
        if (disponible.compareTo(montant) < 0) {
            String motif = "Budget formation insuffisant pour " + anneeBudgetaire
                    + " : disponible=" + disponible + " TND, requis=" + montant + " TND.";
            journal.tracerEchec(ModuleSimule.COMPTABILITE, SensEchange.RECEPTION,
                    "reponse_budget_formation", source, contenu, motif);
            return new ResultatBudgetFormation(false, null, motif);
        }

        budget.setMontantEngage(budget.getMontantEngage().add(montant).setScale(3, RoundingMode.HALF_UP));
        String reference = "BUD-" + anneeBudgetaire + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        EngagementBudgetFormation engagement = existant != null ? existant : new EngagementBudgetFormation();
        engagement.setInscriptionId(inscriptionId);
        engagement.setAnnee(anneeBudgetaire);
        engagement.setMontant(montant);
        engagement.setReferenceBudget(reference);
        engagement.setStatut(StatutEngagement.ENGAGE);
        engagement.setDateEngagement(LocalDate.now());
        engagement.setDateLiberation(null);
        engagementRepo.save(engagement);

        journal.tracer(ModuleSimule.COMPTABILITE, SensEchange.RECEPTION, "accuse_budget_formation", reference,
                "Budget engagé pour " + source + " (" + montant + " TND)");
        return new ResultatBudgetFormation(true, reference, "Budget engagé");
    }

    /**
     * Libère de façon idempotente l'engagement budgétaire d'une inscription annulée,
     * en utilisant l'année budgétaire enregistrée lors de l'engagement.
     */
    @Transactional
    public void libererBudgetFormation(Long inscriptionId) {
        EngagementBudgetFormation engagement = engagementRepo.findByInscriptionId(inscriptionId).orElse(null);
        if (engagement == null || engagement.getStatut() != StatutEngagement.ENGAGE) {
            return;
        }

        BudgetFormation budget = budgetRepo.findByAnneeForUpdate(engagement.getAnnee())
                .orElseThrow(() -> new BusinessException(
                        "Budget formation introuvable pour l'année " + engagement.getAnnee()));

        BigDecimal nouveauEngage = budget.getMontantEngage().subtract(engagement.getMontant())
                .max(BigDecimal.ZERO)
                .setScale(3, RoundingMode.HALF_UP);
        budget.setMontantEngage(nouveauEngage);

        engagement.setStatut(StatutEngagement.LIBERE);
        engagement.setDateLiberation(LocalDate.now());

        String source = "INSCRIPTION-" + inscriptionId;
        String contenu = "annee=" + engagement.getAnnee() + "; montant_libere=" + engagement.getMontant();
        journal.tracer(ModuleSimule.COMPTABILITE, SensEchange.ENVOI,
                "liberer_budget_formation", source, contenu);
        journal.tracer(ModuleSimule.COMPTABILITE, SensEchange.RECEPTION,
                "accuse_liberation_budget", engagement.getReferenceBudget(),
                "Budget libéré pour " + source);
    }

    private String echanger(String operation, String source, String contenu) {
        String reference = "ECR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        journal.tracer(ModuleSimule.COMPTABILITE, SensEchange.ENVOI, operation, source, contenu);
        journal.tracer(ModuleSimule.COMPTABILITE, SensEchange.RECEPTION, "accuse_" + operation, reference,
                "Écriture enregistrée pour " + source);
        return reference;
    }
}
