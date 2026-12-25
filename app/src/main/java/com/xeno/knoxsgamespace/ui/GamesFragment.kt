package com.xeno.knoxsgamespace.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_games, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        recyclerView = view.findViewById<RecyclerView>(R.id.rvGames).apply {
            layoutManager = LinearLayoutManager(requireContext())
            setHasFixedSize(true)
        }
        countView = view.findViewById(R.id.tvCount)
        gameManager = GameLibraryManager(requireContext())
        gameAdapter = GamesAdapter(
            onGameClick = { packageName ->
                val launched = gameManager?.launchGame(packageName) == true
                if (!launched) {
                    Toast.makeText(
                        requireContext(),
                        "Unable to launch this game.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
        recyclerView?.adapter = gameAdapter
        refreshGames()
    }

    override fun onResume() {
        super.onResume()
        refreshGames()
    }

    private fun refreshGames() {
        val manager = gameManager ?: return
        val adapter = gameAdapter ?: return
        val games = try {
            manager.detectGames()
        } catch (_: Exception) {
            emptyList()
        }
        adapter.submitGames(games)
        countView?.text = "Detected ${games.size} games"
    }

    override fun onDestroyView() {
        recyclerView?.adapter = null
        recyclerView = null
        countView = null
        gameAdapter = null
        gameManager = null
        super.onDestroyView()
    }

    private class GamesAdapter(
        private val onGameClick: (String) -> Unit
    ) : RecyclerView.Adapter<GamesAdapter.GameViewHolder>() {

        private var games: List<GameLibraryManager.GameEntry> = emptyList()

        fun submitGames(newGames: List<GameLibraryManager.GameEntry>) {
            games = newGames.toList()
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GameViewHolder {
            val row = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_game, parent, false)
            return GameViewHolder(row)
        }

        override fun onBindViewHolder(holder: GameViewHolder, position: Int) {
            val game = games[position]
            holder.name.text = game.label
            holder.packageName.text = game.packageName
            holder.itemView.setOnClickListener {
                onGameClick(game.packageName)
            }
        }

        override fun getItemCount(): Int = games.size

        class GameViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val name: TextView = itemView.findViewById(R.id.tvGameName)
            val packageName: TextView = itemView.findViewById(R.id.tvGamePkg)
        }
    }
}
