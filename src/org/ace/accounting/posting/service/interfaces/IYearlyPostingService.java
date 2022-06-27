package org.ace.accounting.posting.service.interfaces;

import java.util.Date;

import org.ace.accounting.dto.YPDto;
import org.ace.accounting.system.branch.Branch;
import org.ace.java.component.SystemException;

public interface IYearlyPostingService {
	public void handleYearlyPosting(Date postingDate, YPDto tDto, YPDto plDto);

	void createHOClosingForManulProcess(Branch closingBranch, Branch ibsBranch, YPDto plAc) throws SystemException;
}
