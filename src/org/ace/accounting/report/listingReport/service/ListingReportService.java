package org.ace.accounting.report.listingReport.service;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import javax.annotation.Resource;

import org.ace.accounting.dto.CashBookDTO;
import org.ace.accounting.dto.CoaListingDto;
import org.ace.accounting.dto.VLdto;
import org.ace.accounting.dto.VPFTdto;
import org.ace.accounting.dto.VPdto;
import org.ace.accounting.report.CashBookCriteria;
import org.ace.accounting.report.listingReport.persistence.interfaces.IListingReportDAO;
import org.ace.accounting.report.listingReport.service.interfaces.IListingReportService;
import org.ace.accounting.system.branch.Branch;
import org.ace.accounting.system.currency.Currency;
import org.ace.accounting.web.listing.TransactionType;
import org.ace.accounting.web.listing.VoucherListingType;
import org.ace.java.component.SystemException;
import org.ace.java.component.persistence.exception.DAOException;
import org.ace.java.component.service.BaseService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service(value = "ListingReportService")
public class ListingReportService extends BaseService implements IListingReportService {

	@Resource(name = "ListingReportDAO")
	private IListingReportDAO listingReportDAO;

	@Transactional(propagation = Propagation.REQUIRED)
	public List<CoaListingDto> findAllCoaList() {
		List<CoaListingDto> result = null;
		try {
			result = listingReportDAO.findAllCoaList();
		} catch (DAOException e) {
			throw new SystemException(e.getErrorCode(), "Failed to find ChartOfAccount", e);
		}
		return result;

	}

	@Override
	@Transactional(propagation = Propagation.REQUIRED, readOnly = true)
	public List<VLdto> findVoucherListingReport(VoucherListingType type, Date startDate, Date endDate, Branch branch, Currency currency, Boolean isOnlyVoucher, boolean reverse) {
		List<VLdto> result;
		try {
			result = listingReportDAO.findVoucherListingReport(type, startDate, endDate, branch, currency, isOnlyVoucher, reverse);
		} catch (DAOException e) {
			throw new SystemException(e.getErrorCode(), "Failed to find voucher listing report)", e);
		}
		return result;
	}

	/**
	 * @see org.ace.accounting.report.listingReport.service.interfaces.IListingReportService#findCashbookListingReport(
	 *      org.ace.accounting.report.CashBookCriteria)
	 */
	@Transactional(propagation = Propagation.REQUIRED, readOnly = true)
	public List<CashBookDTO> findCashbookListingReport(CashBookCriteria criteria) {
		List<CashBookDTO> result;
		try {
			result = listingReportDAO.findCashbookListingReport(criteria);
		} catch (DAOException e) {
			throw new SystemException(e.getErrorCode(), "Failed to find cashbook listing report)", e);
		}
		return result;
	}

	public List<VPFTdto> findFromVoucherNo(Date startDate, Date endDate, Branch branch) {
		List<VPFTdto> result = null;
		try {
			result = listingReportDAO.findFromVoucherNo(startDate, endDate, branch);
		} catch (DAOException e) {
			throw new SystemException(e.getErrorCode(), "Failed to find voucherno", e);
		}
		return result;

	}

	public List<VPFTdto> findFromVoucherNoForGenJournal(VoucherListingType type, Date startDate, Date endDate, Branch branch, Currency currency, TransactionType tType) {
		List<VPFTdto> result = null;
		try {
			result = listingReportDAO.findFromVoucherNoForGenJournal(type, startDate, endDate, branch, currency, tType);
		} catch (DAOException e) {
			throw new SystemException(e.getErrorCode(), "Failed to find voucherno", e);
		}
		return result;

	}

	public List<VPdto> findVoucherPrintingByVoucherNo(Date startDate, Date endDate, String fromEno, String toEno) {
		List<VPdto> result = null;
		try {
			result = listingReportDAO.findVoucherPrintingByVoucherNo(startDate, endDate, fromEno, toEno);
		} catch (DAOException e) {
			throw new SystemException(e.getErrorCode(), "Failed to Find Voucher By VoucherNo", e);
		}

		return result;

	}

	public List<VPdto> findVoucherPrinting(Date startDate, Date endDate) {
		List<VPdto> result = null;
		try {
			result = listingReportDAO.findVoucherPrinting(startDate, endDate);
		} catch (DAOException e) {
			throw new SystemException(e.getErrorCode(), "Failed to find voucher Printing", e);
		}
		return result;
	}

	@Override
	@Transactional(propagation = Propagation.REQUIRED, readOnly = true)
	public List<VLdto> findGenJournalListingReport(VoucherListingType type, Date startDate, Date endDate, Branch branch, Currency currency, TransactionType tType) {
		List<VLdto> result;
		try {
			result = listingReportDAO.findGenLournalListingReport(type, startDate, endDate, branch, currency, tType);
			VLdto grandTotal = getGrandTotal(result);
		} catch (DAOException e) {
			throw new SystemException(e.getErrorCode(), "Failed to find General Journal listing report)", e);
		}
		return result;
	}

	public VLdto getGrandTotal(List<VLdto> result) {

		double credit = 0;
		double debit = 0;

		double credit_Home = 0;
		double debit_Home = 0;

		for (VLdto dto : result) {

			debit += dto.getDebit() == null ? 0 : dto.getDebit().doubleValue();
			credit += dto.getCredit() == null ? 0 : dto.getCredit().doubleValue();
			// crCredit_Home += dto.getCrCredit_Home() == null ? 0 :
			// dto.getCrCredit_Home().doubleValue();
			// trCredit_Home += dto.getTrCredit_Home() == null ? 0 :
			// dto.getTrCredit_Home().doubleValue();
		}
		VLdto grandTotal = new VLdto(new BigDecimal(debit), new BigDecimal(credit));
		return grandTotal;
	}

}