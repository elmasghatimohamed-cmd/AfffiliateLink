package ma.affilatelink.affiliate.services.implementation;

import lombok.RequiredArgsConstructor;
import ma.affilatelink.affiliate.entities.Click;
import ma.affilatelink.affiliate.entities.Commission;
import ma.affilatelink.affiliate.entities.Conversion;
import ma.affilatelink.affiliate.repositories.CommissionRepository;
import ma.affilatelink.affiliate.services.BudgetService;
import ma.affilatelink.affiliate.services.CommissionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class CommissionServiceImpl implements CommissionService {

    private final BudgetService budgetService;
    private final CommissionRepository commissionRepository;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean createPending(Long campaignId, Click click, Conversion conversion, BigDecimal amount) {
        if (!budgetService.tryReserve(campaignId, amount)) {
            return false;
        }
        commissionRepository.save(new Commission(campaignId, click, conversion, amount));
        return true;
    }
}
