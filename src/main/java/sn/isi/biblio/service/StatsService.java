package sn.isi.biblio.service;

import sn.isi.biblio.dao.StatsDao;
import sn.isi.biblio.dao.StatsDao.BookStat;
import sn.isi.biblio.dao.StatsDao.CategoryStat;
import sn.isi.biblio.dao.StatsDao.Occupancy;
import sn.isi.biblio.dao.StatsDao.StudentStat;
import sn.isi.biblio.dao.StatsDaoImpl;

import java.util.List;

public class StatsService {

    public static final int TOP_SIZE = 5;

    private final StatsDao statsDao;

    public StatsService() {
        this(new StatsDaoImpl());
    }

    public StatsService(StatsDao statsDao) {
        this.statsDao = statsDao;
    }

    public List<BookStat> topBooks() {
        return statsDao.topBooks(TOP_SIZE);
    }

    public List<CategoryStat> loansByCategory() {
        return statsDao.loansByCategory();
    }

    public List<StudentStat> topStudents() {
        return statsDao.topStudents(TOP_SIZE);
    }

    public Occupancy occupancy() {
        return statsDao.occupancy();
    }
}
