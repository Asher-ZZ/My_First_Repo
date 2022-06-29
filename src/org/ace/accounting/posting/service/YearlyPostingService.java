package org.ace.accounting.posting.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.annotation.Resource;

import org.ace.accounting.common.SystemConstants;
import org.ace.accounting.common.utils.BusinessUtil;
import org.ace.accounting.common.utils.DateUtils;
import org.ace.accounting.dto.YPDto;
import org.ace.accounting.posting.persistence.interfaces.IYearlyPostingDAO;
import org.ace.accounting.posting.service.interfaces.IYearlyPostingService;
import org.ace.accounting.system.branch.Branch;
import org.ace.accounting.system.chartaccount.AccountType;
import org.ace.accounting.system.chartaccount.CcoaHistory;
import org.ace.accounting.system.chartaccount.CurrencyChartOfAccount;
import org.ace.accounting.system.chartaccount.persistence.interfaces.ICcoaDAO;
import org.ace.accounting.system.chartaccount.service.interfaces.ICcoaService;
import org.ace.accounting.system.chartaccount.service.interfaces.ICoaService;
import org.ace.accounting.system.currency.Currency;
import org.ace.accounting.system.rateinfo.RateInfo;
import org.ace.accounting.system.rateinfo.persistence.interfaces.IRateInfoDAO;
import org.ace.accounting.system.systempost.SystemPost;
import org.ace.accounting.system.systempost.service.interfaces.ISystemPostService;
import org.ace.accounting.system.tlf.TLF;
import org.ace.accounting.system.tlf.service.interfaces.ITLFService;
import org.ace.accounting.system.tlfhist.TLFHIST;
import org.ace.accounting.system.trantype.TranCode;
import org.ace.accounting.system.trantype.TranType;
import org.ace.accounting.system.trantype.persistence.interfaces.ITranTypeDAO;
import org.ace.java.component.SystemException;
import org.ace.java.component.persistence.exception.DAOException;
import org.ace.java.component.service.BaseService;
import org.ace.java.component.service.interfaces.IDataRepService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service(value = "YearlyPostingService")
public class YearlyPostingService extends BaseService implements IYearlyPostingService {
	@Resource(name = "DataRepService")
	private IDataRepService<SystemPost> systemPostDataService;

	@Resource(name = "SystemPostService")
	private ISystemPostService systemPostService;

	@Resource(name = "TLFService")
	private ITLFService tlfService;

	@Resource(name = "DataRepService")
	private IDataRepService<TLF> tlfDataService;

	@Resource(name = "DataRepService")
	private IDataRepService<TLFHIST> tlfHistDataService;

	@Resource(name = "CcoaService")
	private ICcoaService ccoaService;

	@Resource(name = "DataRepService")
	private IDataRepService<CcoaHistory> ccoaHistDataService;

	@Resource(name = "DataRepService")
	private IDataRepService<CurrencyChartOfAccount> ccoaDataService;

	@Resource(name = "CoaService")
	private ICoaService coaService;

	@Resource(name = "YearlyPostingDAO")
	private IYearlyPostingDAO yearlyPostingDAO;

	@Resource(name = "CcoaDAO")
	private ICcoaDAO ccoaDAO;

	@Resource(name = "RateInfoDAO")
	private IRateInfoDAO rateInfoDAO;

	@Resource(name = "TranTypeDAO")
	private ITranTypeDAO tranTypeDAO;

	@Resource(name = "TLFService")
	private ITLFService tLFService;

	@Transactional(propagation = Propagation.REQUIRED)
	public void handleYearlyPosting(Date postingDate, YPDto plAc) {
		try {
			String budgetYear = BusinessUtil.getBudgetInfo(DateUtils.plusYears(postingDate, 1), 2);
			SystemPost sysPost = systemPostService.findbyPostingName(SystemConstants.YEARPOST);
			sysPost.setPostingDate(BusinessUtil.getBudgetEndDate());

			systemPostDataService.update(sysPost);

			yearlyPostingDAO.moveTlfToHistory(postingDate);
			yearlyPostingDAO.moveCcoaToHistory(budgetYear, plAc);
			yearlyPostingDAO.moveSetupToHistory();
			// yearlyPostingDAO.increaseBudgetYear();

			/* For setup table update after yearly posting */
			yearlyPostingDAO.increaseSetupBudgetYear();

		} catch (DAOException de) {
			throw new SystemException(de.getErrorCode(), "Failed to handle yearly posting.", de);
		}
	}

	@Override
	@Transactional(propagation = Propagation.REQUIRED)
	public void createHOClosingForManulProcess(Branch closingBranch, Branch ibsBranch, YPDto plAc) throws SystemException {
		try {

			List<CurrencyChartOfAccount> ccoaList = new ArrayList<>();
			List<TLF> tlfList = new ArrayList<>();

			ccoaList = ccoaDAO.findCCOAforHOClosing(closingBranch.getId());

			List<CurrencyChartOfAccount> iCcoaList = ccoaDAO.findCCOAByCOAIDAndBranchIdForHOClosing(plAc.getId(), ibsBranch.getId());
			// create tlf for closing branch and HO branch and add to new list
			if (!ccoaList.isEmpty()) {
				tlfList = createTLFListForHOClosing(ccoaList, iCcoaList, ibsBranch);
				tLFService.addVoucher(tlfList);
			}

		} catch (DAOException e) {
			throw new SystemException(e.getErrorCode(), "Fail to create IbsClosing");
		}

		// inter to db
	}

	private List<TLF> createTLFListForClosing(List<CurrencyChartOfAccount> ccoaList, List<CurrencyChartOfAccount> interbranchCCOAList, Branch closingBranch) {
		List<TLF> tlfList = new ArrayList<>();

		BigDecimal homeAmount;
		BigDecimal localAmount;
		String narration;
		TranType DTranType;
		TranType CTranType;
		Currency currency;
		BigDecimal homeExchangeRate;
		Branch branch;
		List<RateInfo> rateList;
		boolean reverse;
		boolean paid;
		String referenceType;
		Date settlementDate;

		rateList = rateInfoDAO.findAll();
		DTranType = tranTypeDAO.findByTransCode(TranCode.TRDEBIT);
		CTranType = tranTypeDAO.findByTransCode(TranCode.TRCREDIT);
		homeExchangeRate = BigDecimal.ONE;
		narration = "T/R to HO for Final closing";
		branch = closingBranch;
		reverse = false;
		paid = true;
		referenceType = "IBS_CLOSING";
		settlementDate = new Date();
		Date budgetStartDate = BusinessUtil.getBudgetStartDate();
		Date budgetEndDate = BusinessUtil.getBudgetEndDate();
		int month = (DateUtils.monthsBetween(budgetStartDate, budgetEndDate, false, false)) + 1;

		String cVoucherNo = tLFService.getVoucherNoForVocherTypes(TranCode.TRCREDIT);
		String dVoucherNo = tLFService.getVoucherNoForVocherTypes(TranCode.TRDEBIT);

		for (CurrencyChartOfAccount ccoa : ccoaList) {
			String voucherNo = ccoa.getCoa().getAcType().equals(AccountType.I) ? cVoucherNo : dVoucherNo;
			TranType tranType = ccoa.getCoa().getAcType().equals(AccountType.I) ? CTranType : DTranType;
			TranType iTranType = ccoa.getCoa().getAcType().equals(AccountType.I) ? DTranType : CTranType;

			/*
			 * if (ccoa.getCurrency().getIsHomeCur()) { homeAmount =
			 * ccoa.getMonthlyRate().getM12(); } else { homeExchangeRate =
			 * rateList.stream().filter(rateInfo ->
			 * rateInfo.getCurrency().equals(ccoa.getCurrency()))
			 * .filter(rateInfo ->
			 * rateInfo.getRateType().equals(RateType.TT)).findAny().get().
			 * getExchangeRate(); homeAmount =
			 * ccoa.getMonthlyRate().getM12().multiply(homeExchangeRate); }
			 * 
			 * localAmount = ccoa.getMonthlyRate().getM12();
			 */
			/*
			 * localAmount = ccoa.getMsrcRate().getMsrc12(); homeAmount =
			 * ccoa.getMsrcRate().getMsrc12();
			 */
			localAmount = changeMonth(month, ccoa);
			homeAmount = localAmount;
			currency = ccoa.getCurrency();

			TLF tlf = new TLF(ccoa, voucherNo, homeAmount, localAmount, narration, iTranType, currency, homeExchangeRate, branch, reverse, paid, referenceType, settlementDate);
			CurrencyChartOfAccount iCCOA = null;

			for (CurrencyChartOfAccount c : interbranchCCOAList) {
				if (c.getCurrency().equals(currency)) {
					iCCOA = c;
					break;
				}
			}

			TLF iTlf = new TLF(iCCOA, voucherNo, homeAmount, localAmount, narration, tranType, currency, homeExchangeRate, branch, reverse, paid, referenceType, settlementDate);

			tlfList.add(tlf);
			tlfList.add(iTlf);

		}

		return tlfList;
	}

	private List<TLF> createTLFListForHOClosing(List<CurrencyChartOfAccount> ccoaList, List<CurrencyChartOfAccount> interbranchCCOAList, Branch closingBranch) {
		List<TLF> tlfList = new ArrayList<>();

		BigDecimal homeAmount;
		BigDecimal localAmount;
		String narration;
		TranType DTranType;
		TranType CTranType;
		Currency currency;
		BigDecimal homeExchangeRate;
		Branch branch;
		List<RateInfo> rateList;
		boolean reverse;
		boolean paid;
		String referenceType;
		Date settlementDate;

		rateList = rateInfoDAO.findAll();
		DTranType = tranTypeDAO.findByTransCode(TranCode.TRDEBIT);
		CTranType = tranTypeDAO.findByTransCode(TranCode.TRCREDIT);
		homeExchangeRate = BigDecimal.ONE;
		narration = "HO for Final closing";
		branch = closingBranch;
		reverse = false;
		paid = true;
		referenceType = "HO_CLOSING";
		settlementDate = new Date();
		Date budgetStartDate = BusinessUtil.getBudgetStartDate();
		Date budgetEndDate = BusinessUtil.getBudgetEndDate();
		int month = (DateUtils.monthsBetween(budgetStartDate, budgetEndDate, false, false)) + 1;

		String cVoucherNo = tLFService.getVoucherNoForVocherTypes(TranCode.TRCREDIT);
		String dVoucherNo = tLFService.getVoucherNoForVocherTypes(TranCode.TRDEBIT);

		for (CurrencyChartOfAccount ccoa : ccoaList) {

			String voucherNo = ccoa.getCoa().getAcType().equals(AccountType.I) ? cVoucherNo : dVoucherNo;
			TranType tranType = ccoa.getCoa().getAcType().equals(AccountType.I) ? CTranType : DTranType;
			TranType iTranType = ccoa.getCoa().getAcType().equals(AccountType.I) ? DTranType : CTranType;

			/*
			 * String voucherNo =
			 * ccoa.getCoa().getAcType().equals(AccountType.I) ? dVoucherNo :
			 * cVoucherNo; TranType tranType =
			 * ccoa.getCoa().getAcType().equals(AccountType.I) ? DTranType :
			 * CTranType; TranType iTranType =
			 * ccoa.getCoa().getAcType().equals(AccountType.I) ? CTranType :
			 * DTranType;
			 */
			localAmount = changeMonth(month, ccoa);
			homeAmount = localAmount;
			currency = ccoa.getCurrency();

			TLF tlf = new TLF(ccoa, voucherNo, homeAmount, localAmount, narration, iTranType, currency, homeExchangeRate, branch, reverse, paid, referenceType, settlementDate);
			CurrencyChartOfAccount iCCOA = null;

			for (CurrencyChartOfAccount c : interbranchCCOAList) {
				if (c.getCurrency().equals(currency)) {
					iCCOA = c;
					break;
				}
			}

			TLF iTlf = new TLF(iCCOA, voucherNo, homeAmount, localAmount, narration, tranType, currency, homeExchangeRate, branch, reverse, paid, referenceType, settlementDate);

			tlfList.add(tlf);
			tlfList.add(iTlf);

		}

		return tlfList;
	}

	public BigDecimal changeMonth(int month, CurrencyChartOfAccount ccoa) {
		BigDecimal amt = null;
		switch (month) {
			case 1:
				amt = ccoa.getMsrcRate().getMsrc1();
				break;
			case 2:
				amt = ccoa.getMsrcRate().getMsrc2();
				break;
			case 3:
				amt = ccoa.getMsrcRate().getMsrc3();
				break;
			case 4:
				amt = ccoa.getMsrcRate().getMsrc4();
				break;
			case 5:
				amt = ccoa.getMsrcRate().getMsrc5();
				break;
			case 6:
				amt = ccoa.getMsrcRate().getMsrc6();
				break;
			case 7:
				amt = ccoa.getMsrcRate().getMsrc7();
				break;
			case 8:
				amt = ccoa.getMsrcRate().getMsrc8();
				break;
			case 9:
				amt = ccoa.getMsrcRate().getMsrc9();
				break;
			case 10:
				amt = ccoa.getMsrcRate().getMsrc10();
				break;
			case 11:
				amt = ccoa.getMsrcRate().getMsrc11();
				break;
			case 12:
				amt = ccoa.getMsrcRate().getMsrc12();
				break;
			default:
				break;

		}
		return amt;
	}

}