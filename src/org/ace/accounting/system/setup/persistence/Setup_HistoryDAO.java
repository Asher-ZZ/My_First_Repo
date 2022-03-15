package org.ace.accounting.system.setup.persistence;

import java.util.List;

import javax.persistence.NoResultException;
import javax.persistence.PersistenceException;
import javax.persistence.Query;

import org.ace.accounting.system.setup.SetupHistory;
import org.ace.accounting.system.setup.persistence.interfaces.ISetup_HistoryDAO;
import org.ace.java.component.persistence.BasicDAO;
import org.ace.java.component.persistence.exception.DAOException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository("Setup_HistoryDAO")
public class Setup_HistoryDAO extends BasicDAO implements ISetup_HistoryDAO {

	@SuppressWarnings("unchecked")
	@Transactional(propagation = Propagation.REQUIRED)
	public List<SetupHistory> findAll() throws DAOException {
		List<SetupHistory> result = null;
		try {
			Query q = em.createNamedQuery("SetupHistory.findAll");
			result = q.getResultList();
			em.flush();
		} catch (PersistenceException pe) {
			throw translate("Failed to find all of User", pe);
		}
		return result;
	}

	@Transactional(propagation = Propagation.REQUIRED)
	public String findSetupHistoryValueByVariable(String variable, String budget) throws DAOException {
		String result = null;
		try {
			Query q = em.createNamedQuery("SetupHistory.findSetupHistoryValueByVariable");
			q.setParameter("variable", variable);
			q.setParameter("budget", budget);
			result = (String) q.getSingleResult();
			em.flush();
		} catch (NoResultException e) {
			return null;
		} catch (PersistenceException pe) {
			throw translate("Failed to find all of User", pe);
		}
		return result;
	}

	@Transactional(propagation = Propagation.REQUIRED)
	public void updateSetupHistoryValueByVariable(String variable, String value) {
		try {
			Query q = em.createNamedQuery("SetupHistory.updateSetupValueByVariable");
			q.setParameter("variable", variable);
			q.setParameter("value", value);
			q.executeUpdate();
			em.flush();
		} catch (PersistenceException pe) {
			throw translate("Failed to find all of User", pe);
		}
	}

}
