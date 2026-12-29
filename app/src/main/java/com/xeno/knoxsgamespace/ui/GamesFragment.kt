package com.xeno.knoxsgamespace.ui

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.engine.GameLibraryManager

class GamesFragment : Fragment() {
    private var recyclerView: RecyclerView? = null
    private var countView: TextView? = null
    private var gameManager: GameLibraryManager? = null
    private var gameAdapter: GamesAdapter? = null
    private var searchText = ""
    private var allGames: List<GameLibraryManager.GameEntry> = emptyList()
    private var favoritesOnly = false
    private val favoriteSet = linkedSetOf<String>()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_games, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val prefs = requireContext().getSharedPreferences("knox_prefs", 0)
        favoriteSet.addAll(prefs.getStringSet("favorite_games", emptySet()).orEmpty())
        recyclerView = view.findViewById<RecyclerView>(R.id.rvGames).apply {
            layoutManager = LinearLayoutManager(requireContext()); setHasFixedSize(true)
        }
        countView = view.findViewById(R.id.tvCount)
        gameManager = GameLibraryManager(requireContext())
        gameAdapter = GamesAdapter(
            onGameClick = { pkg ->
                if (gameManager?.launchGame(pkg) != true) Toast.makeText(requireContext(),"Unable to launch this game.",Toast.LENGTH_SHORT).show()
            },
            onFavoriteClick = { pkg ->
                if (!favoriteSet.add(pkg)) favoriteSet.remove(pkg)
                prefs.edit().putStringSet("favorite_games", favoriteSet.toSet()).apply()
                applyFilter()
            }
        )
        recyclerView?.adapter = gameAdapter
        view.findViewById<EditText>(R.id.etGameSearch).addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int) {}
            override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int) { searchText=s?.toString().orEmpty();applyFilter() }
            override fun afterTextChanged(s:Editable?) {}
        })
        view.findViewById<Button>(R.id.btnFavorites).setOnClickListener {
            favoritesOnly=!favoritesOnly
            it as Button
            it.text=if(favoritesOnly)"Show All Games" else "Show Favorites Only"
            applyFilter()
        }
        refreshGames()
    }
    override fun onResume(){super.onResume();refreshGames()}
    private fun refreshGames(){
        allGames=try{gameManager?.detectGames().orEmpty()}catch(_:Exception){emptyList()}
        gameAdapter?.setAll(allGames,favoriteSet)
        applyFilter()
    }
    private fun applyFilter(){
        val all=allGames
        val filtered=all.filter { g ->
            (!favoritesOnly || g.packageName in favoriteSet) &&
                (g.label.contains(searchText,true) || g.packageName.contains(searchText,true))
        }
        gameAdapter?.submitGames(filtered,favoriteSet)
        countView?.text="Showing ${filtered.size} / ${all.size} games"
    }
    override fun onDestroyView(){
        recyclerView?.adapter=null;recyclerView=null;countView=null;gameAdapter=null;gameManager=null;allGames=emptyList()
        super.onDestroyView()
    }
    private class GamesAdapter(
        private val onGameClick:(String)->Unit,
        private val onFavoriteClick:(String)->Unit
    ):RecyclerView.Adapter<GamesAdapter.GameViewHolder>(){
        private var games:List<GameLibraryManager.GameEntry> = emptyList()
        private var favorites:Set<String> = emptySet()
        fun setAll(list:List<GameLibraryManager.GameEntry>,fav:Set<String>){games=list;favorites=fav.toSet();notifyDataSetChanged()}
        fun submitGames(list:List<GameLibraryManager.GameEntry>,fav:Set<String>){games=list.toList();favorites=fav.toSet();notifyDataSetChanged()}
        override fun onCreateViewHolder(parent:ViewGroup,viewType:Int):GameViewHolder{
            return GameViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_game,parent,false))
        }
        override fun onBindViewHolder(holder:GameViewHolder,position:Int){
            val game=games[position]
            holder.name.text=game.label;holder.packageName.text=game.packageName
            holder.favorite.text=if(game.packageName in favorites)"★" else "☆"
            holder.itemView.setOnClickListener{onGameClick(game.packageName)}
            holder.favorite.setOnClickListener{onFavoriteClick(game.packageName)}
        }
        override fun getItemCount()=games.size
        class GameViewHolder(itemView:View):RecyclerView.ViewHolder(itemView){
            val name:TextView=itemView.findViewById(R.id.tvGameName)
            val packageName:TextView=itemView.findViewById(R.id.tvGamePkg)
            val favorite:Button=itemView.findViewById(R.id.btnFavorite)
        }
    }
}